package cl.duocuc.pedidos360.report.service;

import cl.duocuc.pedidos360.report.domain.OrderEventRecord;
import cl.duocuc.pedidos360.report.events.OrderEvent;
import cl.duocuc.pedidos360.report.messaging.InvalidEventException;
import cl.duocuc.pedidos360.report.repository.OrderEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de dominio: valida el evento y lo guarda una sola vez. No sabe nada de Kafka. */
@Service
public class OrderEventService {

    private final OrderEventRepository repository;

    public OrderEventService(OrderEventRepository repository) {
        this.repository = repository;
    }

    /** @return false si el evento ya había sido procesado (entrega repetida). */
    @Transactional
    public boolean register(OrderEvent event, int partition, long offset) {
        validate(event);
        if (repository.existsById(event.eventId())) {
            return false;
        }
        repository.save(new OrderEventRecord(event.eventId(), event.eventType(), event.orderId(), event.status(),
                event.total(), event.occurredAt(), event.orderCreatedAt(), partition, offset));
        return true;
    }

    private void validate(OrderEvent event) {
        if (event == null) {
            throw new InvalidEventException("Mensaje vacío");
        }
        if (isBlank(event.eventId()) || isBlank(event.eventType()) || isBlank(event.status())
                || event.orderId() == null || event.occurredAt() == null) {
            throw new InvalidEventException("Faltan campos obligatorios (eventId, eventType, status, orderId, occurredAt)");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
