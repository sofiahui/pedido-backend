package cl.duocuc.pedidos360.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record KpiReport(
        Instant generatedAt,
        int totalOrders,
        long totalEvents,
        BigDecimal totalSales,
        List<HourlySales> salesPerHour,
        Double averageLeadTimeMinutes,
        int deliveredOrders,
        Map<String, Long> activeStatuses,
        List<RecentEvent> recentEvents) {

    public record HourlySales(Instant hour, long orders, BigDecimal amount) {
    }

    public record RecentEvent(String eventType, Long orderId, String status, Instant occurredAt,
                              int partition, long offset) {
    }
}
