package cl.duocuc.pedidos360.audit.controller;

import cl.duocuc.pedidos360.audit.domain.AuditRecord;
import cl.duocuc.pedidos360.audit.service.AuditEventService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Solo lectura: la auditoría no se puede crear ni modificar por la API. */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditEventService service;

    public AuditController(AuditEventService service) {
        this.service = service;
    }

    @GetMapping("/events")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public List<AuditRecord> events(
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.search(orderId, actor, action, from, to);
    }
}
