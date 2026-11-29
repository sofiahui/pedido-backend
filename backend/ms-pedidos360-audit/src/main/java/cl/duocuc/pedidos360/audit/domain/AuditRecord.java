package cl.duocuc.pedidos360.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_records", indexes = {
        @Index(name = "idx_audit_entity", columnList = "entity_id"),
        @Index(name = "idx_audit_time", columnList = "occurred_at")})
public class AuditRecord {

    @Id
    @Column(length = 64)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String action;

    @Column(length = 30)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(nullable = false, length = 200)
    private String actor;

    @Column(length = 200)
    private String actorRoles;

    @Column(length = 100)
    private String source;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(length = 20)
    private String previousStatus;

    @Column(length = 20)
    private String newStatus;

    @Column(length = 64)
    private String traceId;

    @Column(name = "kafka_partition")
    private int partition;

    @Column(name = "kafka_offset")
    private long offset;

    protected AuditRecord() {
    }

    public AuditRecord(String eventId, String action, String entityType, Long entityId, String actor,
                       String actorRoles, String source, Instant occurredAt, String previousStatus,
                       String newStatus, String traceId, int partition, long offset) {
        this.eventId = eventId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.actor = actor;
        this.actorRoles = actorRoles;
        this.source = source;
        this.occurredAt = occurredAt;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.traceId = traceId;
        this.partition = partition;
        this.offset = offset;
    }

    public String getEventId() { return eventId; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public Long getEntityId() { return entityId; }
    public String getActor() { return actor; }
    public String getActorRoles() { return actorRoles; }
    public String getSource() { return source; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getTraceId() { return traceId; }
    public int getPartition() { return partition; }
    public long getOffset() { return offset; }
}
