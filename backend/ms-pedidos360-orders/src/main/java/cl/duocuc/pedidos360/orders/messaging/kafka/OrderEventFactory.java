package cl.duocuc.pedidos360.orders.messaging.kafka;

import cl.duocuc.pedidos360.orders.domain.Order;
import cl.duocuc.pedidos360.orders.domain.OrderStatus;
import cl.duocuc.pedidos360.orders.events.AuditEvent;
import cl.duocuc.pedidos360.orders.events.OrderEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Traduce un cambio de estado del dominio a los dos eventos de Kafka. */
@Component
public class OrderEventFactory {

    public record Events(OrderEvent order, AuditEvent audit) {
    }

    private final ActorContext actorContext;

    public OrderEventFactory(ActorContext actorContext) {
        this.actorContext = actorContext;
    }

    /** previous es null cuando el pedido se acaba de crear. Debe llamarse dentro de la transacción. */
    public Events from(Order order, OrderStatus previous) {
        String eventType = eventType(order.getStatus());
        String previousStatus = previous == null ? null : previous.name();
        String traceId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        ActorContext.Actor actor = actorContext.current();

        OrderEvent orderEvent = new OrderEvent(
                UUID.randomUUID().toString(), eventType, 1, now, traceId,
                order.getId(), order.getCustomerId(), previousStatus, order.getStatus().name(),
                order.getTotal(), order.getCreatedAt(),
                order.getItems().stream()
                        .map(i -> new OrderEvent.Item(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                        .toList());

        AuditEvent auditEvent = new AuditEvent(
                UUID.randomUUID().toString(), eventType, "ORDER", order.getId(),
                actor.name(), actor.roles(), actor.source(), now,
                previousStatus, order.getStatus().name(), traceId);

        return new Events(orderEvent, auditEvent);
    }

    private static String eventType(OrderStatus status) {
        return switch (status) {
            case CREADO -> "OrderCreated";
            case ACEPTADO -> "OrderAccepted";
            case EN_PREPARACION -> "OrderPreparing";
            case DESPACHADO -> "OrderDispatched";
            case ENTREGADO -> "OrderDelivered";
            case CANCELADO -> "OrderCancelled";
        };
    }
}
