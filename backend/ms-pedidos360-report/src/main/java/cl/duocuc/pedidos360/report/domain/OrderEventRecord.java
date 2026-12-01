package cl.duocuc.pedidos360.report.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/** Un evento ya procesado. La clave primaria es el eventId, lo que hace idempotente al consumidor. */
@Entity
@Table(name = "order_events", indexes = @Index(name = "idx_order_events_order", columnList = "order_id"))
public class OrderEventRecord {

    @Id
    @Column(length = 64)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String eventType;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Instant occurredAt;

    private Instant orderCreatedAt;

    @Column(name = "kafka_partition")
    private int partition;

    @Column(name = "kafka_offset")
    private long offset;

    protected OrderEventRecord() {
    }

    public OrderEventRecord(String eventId, String eventType, Long orderId, String status, BigDecimal total,
                            Instant occurredAt, Instant orderCreatedAt, int partition, long offset) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.orderId = orderId;
        this.status = status;
        this.total = total;
        this.occurredAt = occurredAt;
        this.orderCreatedAt = orderCreatedAt;
        this.partition = partition;
        this.offset = offset;
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public Long getOrderId() { return orderId; }
    public String getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getOrderCreatedAt() { return orderCreatedAt; }
    public int getPartition() { return partition; }
    public long getOffset() { return offset; }
}
