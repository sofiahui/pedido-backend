package cl.duocuc.pedidos360.report.service;

import cl.duocuc.pedidos360.report.dto.KpiReport;
import cl.duocuc.pedidos360.report.events.OrderEvent;
import cl.duocuc.pedidos360.report.messaging.InvalidEventException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({OrderEventService.class, KpiService.class})
class KpiServiceTest {

    private static final Instant CREATED = Instant.parse("2026-11-28T10:00:00Z");

    @Autowired
    private OrderEventService events;

    @Autowired
    private KpiService kpis;

    private static OrderEvent event(String id, String type, long orderId, String status, String total, Instant at) {
        return new OrderEvent(id, type, 1, at, "t", orderId, "c1", null, status, new BigDecimal(total), CREATED);
    }

    @Test
    void calculaVentasPorHoraLeadTimeYEstadosActivos() {
        events.register(event("e1", "OrderCreated", 1, "CREADO", "1000", CREATED), 0, 0);
        events.register(event("e2", "OrderAccepted", 1, "ACEPTADO", "1000", CREATED.plusSeconds(60)), 0, 1);
        events.register(event("e3", "OrderDelivered", 1, "ENTREGADO", "1000", CREATED.plusSeconds(1800)), 0, 2);
        events.register(event("e4", "OrderCreated", 2, "CREADO", "500", CREATED.plusSeconds(10)), 1, 0);
        events.register(event("e5", "OrderAccepted", 2, "ACEPTADO", "500", CREATED.plusSeconds(7200)), 1, 1);

        KpiReport report = kpis.current();

        assertThat(report.totalOrders()).isEqualTo(2);
        assertThat(report.totalSales()).isEqualByComparingTo("1500");
        assertThat(report.salesPerHour()).hasSize(2);
        assertThat(report.averageLeadTimeMinutes()).isEqualTo(30.0);
        assertThat(report.activeStatuses()).containsEntry("ACEPTADO", 1L).containsEntry("CREADO", 0L);
    }

    @Test
    void unEventoRepetidoNoSeCuentaDosVeces() {
        OrderEvent accepted = event("dup", "OrderAccepted", 3, "ACEPTADO", "700", CREATED);

        assertThat(events.register(accepted, 0, 0)).isTrue();
        assertThat(events.register(accepted, 0, 1)).isFalse();

        assertThat(kpis.current().totalSales()).isEqualByComparingTo("700");
    }

    @Test
    void unEventoIncompletoEsInvalido() {
        OrderEvent sinPedido = new OrderEvent("x", "OrderCreated", 1, CREATED, "t", null, "c", null, "CREADO",
                BigDecimal.ONE, CREATED);

        assertThatThrownBy(() -> events.register(sinPedido, 0, 0)).isInstanceOf(InvalidEventException.class);
        assertThatThrownBy(() -> events.register(null, 0, 0)).isInstanceOf(InvalidEventException.class);
    }
}
