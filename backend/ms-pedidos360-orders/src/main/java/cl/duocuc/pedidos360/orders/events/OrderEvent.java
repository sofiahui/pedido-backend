package cl.duocuc.pedidos360.orders.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Evento de negocio publicado en el tópico orders.events. La clave del mensaje es el orderId, así
 * todos los eventos de un pedido caen en la misma partición y se leen en orden.
 */
public record OrderEvent(
        String eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        String traceId,
        Long orderId,
        String customerId,
        String previousStatus,
        String status,
        BigDecimal total,
        Instant orderCreatedAt,
        List<Item> items) {

    public record Item(Long productId, String productName, Integer quantity, BigDecimal unitPrice) {
    }
}
