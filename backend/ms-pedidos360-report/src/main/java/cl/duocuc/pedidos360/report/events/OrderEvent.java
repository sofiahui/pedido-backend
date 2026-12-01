package cl.duocuc.pedidos360.report.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

/** Los campos de orders.events que reportería necesita; los demás se ignoran. */
@JsonIgnoreProperties(ignoreUnknown = true)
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
        Instant orderCreatedAt) {
}
