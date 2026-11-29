package cl.duocuc.pedidos360.audit.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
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
