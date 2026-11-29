package cl.duocuc.pedidos360.audit.service;

import cl.duocuc.pedidos360.audit.events.AuditEvent;
import cl.duocuc.pedidos360.audit.messaging.InvalidEventException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(AuditEventService.class)
class AuditEventServiceTest {

    private static final Instant BASE = Instant.parse("2026-11-28T10:00:00Z");

    @Autowired
    private AuditEventService service;

    private static AuditEvent event(String id, String action, long order, String actor, Instant at) {
        return new AuditEvent(id, action, "ORDER", order, actor, List.of("ROLE_OPERADOR"), "10.0.0.1", at,
                "CREADO", "ACEPTADO", "t");
    }

    @Test
    void filtraPorPedidoActorTipoYFechas() {
        service.register(event("a", "OrderCreated", 1, "ana", BASE), 0, 0);
        service.register(event("b", "OrderAccepted", 1, "beto", BASE.plusSeconds(60)), 0, 1);
        service.register(event("c", "OrderCreated", 2, "ana", BASE.plusSeconds(120)), 1, 0);

        assertThat(service.search(null, null, null, null, null)).extracting("eventId").containsExactly("c", "b", "a");
        assertThat(service.search(1L, null, null, null, null)).hasSize(2);
        assertThat(service.search(null, "ana", null, null, null)).hasSize(2);
        assertThat(service.search(null, null, "OrderAccepted", null, null)).hasSize(1);
        assertThat(service.search(null, null, null, BASE.plusSeconds(30), BASE.plusSeconds(90))).hasSize(1);
        assertThat(service.search(null, "", " ", null, null)).hasSize(3);
    }

    @Test
    void ignoraDuplicadosYRechazaEventosSinActor() {
        AuditEvent ok = event("x", "OrderCreated", 1, "ana", BASE);
        assertThat(service.register(ok, 0, 0)).isTrue();
        assertThat(service.register(ok, 0, 1)).isFalse();

        assertThatThrownBy(() -> service.register(event("y", "OrderCreated", 1, " ", BASE), 0, 2))
                .isInstanceOf(InvalidEventException.class);
    }
}
