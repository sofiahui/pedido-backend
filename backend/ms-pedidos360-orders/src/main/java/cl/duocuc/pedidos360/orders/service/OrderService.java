package cl.duocuc.pedidos360.orders.service;

import cl.duocuc.pedidos360.orders.client.CatalogClient;
import cl.duocuc.pedidos360.orders.client.ProductInfo;
import cl.duocuc.pedidos360.orders.domain.Order;
import cl.duocuc.pedidos360.orders.domain.OrderItem;
import cl.duocuc.pedidos360.orders.domain.OrderStatus;
import cl.duocuc.pedidos360.orders.dto.CreateOrderRequest;
import cl.duocuc.pedidos360.orders.dto.OrderItemRequest;
import cl.duocuc.pedidos360.orders.exception.InvalidOrderTransitionException;
import cl.duocuc.pedidos360.orders.exception.OrderNotFoundException;
import cl.duocuc.pedidos360.orders.repository.OrderRepository;
import cl.duocuc.pedidos360.orders.messaging.kafka.OrderEventFactory;
import cl.duocuc.pedidos360.orders.messaging.kafka.OrderEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cl.duocuc.pedidos360.orders.messaging.producer.OrderCommandProducer;
import java.util.HashMap;

/**
 * Regla de negocio central: la máquina de estados de un pedido.
 * CREADO -> ACEPTADO -> EN_PREPARACION -> DESPACHADO -> ENTREGADO, con CANCELADO
 * disponible hasta antes de DESPACHADO. El mapa de transiciones impide, por
 * construcción, saltarse "aceptar" antes de "despachar".
 */
@Service
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);
    private final OrderCommandProducer orderCommandProducer;

    static {
        ALLOWED_TRANSITIONS.put(OrderStatus.CREADO, EnumSet.of(OrderStatus.ACEPTADO, OrderStatus.CANCELADO));
        ALLOWED_TRANSITIONS.put(OrderStatus.ACEPTADO, EnumSet.of(OrderStatus.EN_PREPARACION, OrderStatus.CANCELADO));
        ALLOWED_TRANSITIONS.put(OrderStatus.EN_PREPARACION, EnumSet.of(OrderStatus.DESPACHADO, OrderStatus.CANCELADO));
        ALLOWED_TRANSITIONS.put(OrderStatus.DESPACHADO, EnumSet.of(OrderStatus.ENTREGADO));
        ALLOWED_TRANSITIONS.put(OrderStatus.ENTREGADO, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.CANCELADO, EnumSet.noneOf(OrderStatus.class));
    }

    private final OrderRepository orderRepository;
    private final CatalogClient catalogClient;

    private final OrderEventFactory eventFactory;
    private final OrderEventPublisher eventPublisher;

    public OrderService(
            OrderRepository orderRepository,
            CatalogClient catalogClient,
            OrderCommandProducer orderCommandProducer,
            OrderEventFactory eventFactory,
            OrderEventPublisher eventPublisher) {

        this.orderRepository = orderRepository;
        this.catalogClient = catalogClient;
        this.orderCommandProducer = orderCommandProducer;
        this.eventFactory = eventFactory;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order createOrder(String customerId, CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerId(customerId);
        order.setStatus(OrderStatus.CREADO);

        for (OrderItemRequest itemRequest : request.items()) {
            ProductInfo product = catalogClient.getProduct(itemRequest.productId());

            OrderItem item = new OrderItem();
            item.setProductId(product.id());
            item.setProductName(product.name());
            item.setQuantity(itemRequest.quantity());
            item.setUnitPrice(product.price());
            order.addItem(item);
        }

        order.recalculateTotal();
        Order saved = orderRepository.save(order);
        publishEvents(saved, null);
        return saved;
    }

    @Transactional(readOnly = true)
    public Order getOrder(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Order> listOrders(String customerId, boolean restrictToOwn) {
        return restrictToOwn ? orderRepository.findByCustomerId(customerId) : orderRepository.findAll();
    }

    
@Transactional
public Order changeStatus(Long id, OrderStatus newStatus) {
    Order order = getOrder(id);
    OrderStatus current = order.getStatus();

    Set<OrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());

    if (!allowed.contains(newStatus)) {
        throw new InvalidOrderTransitionException(current, newStatus);
    }

    if (newStatus == OrderStatus.ACEPTADO) {
        for (OrderItem item : order.getItems()) {
            catalogClient.decrementStock(
                    item.getProductId(),
                    item.getQuantity()
            );
        }
    }

    order.setStatus(newStatus);

    if (newStatus == OrderStatus.ENTREGADO) {
        order.setDeliveredAt(Instant.now());
    }

    Order saved = orderRepository.save(order);

    // Los comandos de RabbitMQ se publican SOLO si la transacción hace commit: así nunca sale
    // un correo, ticket o boleta de un cambio de estado que no quedó guardado en la base.
    publishAfterCommit(() -> publishCommands(saved, newStatus));
    publishEvents(saved, current);

    return saved;
}

    /** Envía el email de cada cambio de estado, el ticket de cocina al ACEPTAR y la boleta al ENTREGAR. */
    private void publishCommands(Order saved, OrderStatus newStatus) {
        String orderId = String.valueOf(saved.getId());

        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", saved.getId());
        payload.put("status", saved.getStatus().name());
        payload.put("customerId", saved.getCustomerId());
        orderCommandProducer.sendEmail(orderId, payload);

        if (newStatus == OrderStatus.ACEPTADO) {
            orderCommandProducer.sendKitchenTicket(orderId, Map.of("orderId", saved.getId()));
        }
        if (newStatus == OrderStatus.ENTREGADO) {
            orderCommandProducer.sendInvoice(orderId, Map.of("orderId", saved.getId()));
        }
    }

    /** Eventos de Kafka (streaming). Se construyen dentro de la transacción y se publican tras el commit. */
    private void publishEvents(Order saved, OrderStatus previous) {
        OrderEventFactory.Events events = eventFactory.from(saved, previous);
        publishAfterCommit(() -> {
            eventPublisher.publish(events.order());
            eventPublisher.publish(events.audit());
        });
    }

    /** Ejecuta la acción tras el commit; si no hay transacción activa (p. ej. en tests), la ejecuta de inmediato. */
    private void publishAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
