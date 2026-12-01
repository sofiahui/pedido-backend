package cl.duocuc.pedidos360.audit.service;

import cl.duocuc.pedidos360.audit.domain.AuditRecord;
import cl.duocuc.pedidos360.audit.events.AuditEvent;
import cl.duocuc.pedidos360.audit.messaging.InvalidEventException;
import cl.duocuc.pedidos360.audit.repository.AuditRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AuditEventService {

    private static final int MAX_RESULTS = 200;

    private final AuditRepository repository;

    public AuditEventService(AuditRepository repository) {
        this.repository = repository;
    }

    /** @return false si el evento ya estaba registrado. */
    @Transactional
    public boolean register(AuditEvent event, int partition, long offset) {
        validate(event);
        if (repository.existsById(event.eventId())) {
            return false;
        }
        String roles = event.actorRoles() == null ? "" : String.join(",", event.actorRoles());
        repository.save(new AuditRecord(event.eventId(), event.action(), event.entityType(), event.entityId(),
                event.actor(), roles, event.source(), event.occurredAt(), event.previousStatus(),
                event.newStatus(), event.traceId(), partition, offset));
        return true;
    }

    @Transactional(readOnly = true)
    public List<AuditRecord> search(Long orderId, String actor, String action, Instant from, Instant to) {
        return repository.search(orderId, blankToNull(actor), blankToNull(action), from, to,
                PageRequest.of(0, MAX_RESULTS));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void validate(AuditEvent event) {
        if (event == null) {
            throw new InvalidEventException("Mensaje vacío");
        }
        if (blankToNull(event.eventId()) == null || blankToNull(event.action()) == null
                || blankToNull(event.actor()) == null || event.entityId() == null || event.occurredAt() == null) {
            throw new InvalidEventException("Faltan campos obligatorios (eventId, action, actor, entityId, occurredAt)");
        }
    }
}
