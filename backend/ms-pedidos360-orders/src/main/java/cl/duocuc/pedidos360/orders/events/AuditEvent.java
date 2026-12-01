package cl.duocuc.pedidos360.orders.events;

import java.time.Instant;
import java.util.List;

/** Registro "quién / qué / cuándo / desde dónde" publicado en el tópico audit.timeline. */
public record AuditEvent(
        String eventId,
        String action,
        String entityType,
        Long entityId,
        String actor,
        List<String> actorRoles,
        String source,
        Instant occurredAt,
        String previousStatus,
        String newStatus,
        String traceId) {
}
