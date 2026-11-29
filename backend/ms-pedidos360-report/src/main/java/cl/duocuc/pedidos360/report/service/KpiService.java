package cl.duocuc.pedidos360.report.service;

import cl.duocuc.pedidos360.report.domain.OrderEventRecord;
import cl.duocuc.pedidos360.report.dto.KpiReport;
import cl.duocuc.pedidos360.report.repository.OrderEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Calcula los KPIs del caso a partir de los eventos recibidos:
 * ventas por hora (pedidos aceptados), lead time (creado hasta entregado) y estados activos.
 */
@Service
public class KpiService {

    private static final List<String> ACTIVE = List.of("CREADO", "ACEPTADO", "EN_PREPARACION", "DESPACHADO");

    private final OrderEventRepository repository;

    public KpiService(OrderEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public KpiReport current() {
        List<OrderEventRecord> events = repository.findAllByOrderByOccurredAtAsc();

        Map<Long, String> latestStatus = new LinkedHashMap<>();
        Map<Instant, BigDecimal> amountByHour = new TreeMap<>();
        Map<Instant, Long> ordersByHour = new TreeMap<>();
        BigDecimal totalSales = BigDecimal.ZERO;
        long leadTimeSeconds = 0;
        int delivered = 0;

        for (OrderEventRecord event : events) {
            latestStatus.put(event.getOrderId(), event.getStatus());

            if ("OrderAccepted".equals(event.getEventType()) && event.getTotal() != null) {
                Instant hour = event.getOccurredAt().truncatedTo(ChronoUnit.HOURS);
                amountByHour.merge(hour, event.getTotal(), BigDecimal::add);
                ordersByHour.merge(hour, 1L, Long::sum);
                totalSales = totalSales.add(event.getTotal());
            }
            if ("OrderDelivered".equals(event.getEventType()) && event.getOrderCreatedAt() != null) {
                leadTimeSeconds += Duration.between(event.getOrderCreatedAt(), event.getOccurredAt()).getSeconds();
                delivered++;
            }
        }

        Map<String, Long> activeStatuses = new LinkedHashMap<>();
        ACTIVE.forEach(status -> activeStatuses.put(status,
                latestStatus.values().stream().filter(status::equals).count()));

        List<KpiReport.HourlySales> perHour = amountByHour.entrySet().stream()
                .map(e -> new KpiReport.HourlySales(e.getKey(), ordersByHour.get(e.getKey()), e.getValue()))
                .toList();

        List<KpiReport.RecentEvent> recent = repository.findTop20ByOrderByOccurredAtDesc().stream()
                .map(e -> new KpiReport.RecentEvent(e.getEventType(), e.getOrderId(), e.getStatus(),
                        e.getOccurredAt(), e.getPartition(), e.getOffset()))
                .toList();

        Double leadTime = delivered == 0 ? null : (leadTimeSeconds / (double) delivered) / 60.0;

        return new KpiReport(Instant.now(), latestStatus.size(), events.size(), totalSales, perHour,
                leadTime, delivered, activeStatuses, recent);
    }
}
