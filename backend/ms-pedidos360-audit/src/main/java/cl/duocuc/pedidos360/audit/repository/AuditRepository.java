package cl.duocuc.pedidos360.audit.repository;

import cl.duocuc.pedidos360.audit.domain.AuditRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AuditRepository extends JpaRepository<AuditRecord, String> {

    @Query("""
            select a from AuditRecord a
            where (:orderId is null or a.entityId = :orderId)
              and (:actor is null or a.actor = :actor)
              and (:action is null or a.action = :action)
              and (:from is null or a.occurredAt >= :from)
              and (:to is null or a.occurredAt <= :to)
            order by a.occurredAt desc
            """)
    List<AuditRecord> search(@Param("orderId") Long orderId, @Param("actor") String actor,
                             @Param("action") String action, @Param("from") Instant from,
                             @Param("to") Instant to, Pageable pageable);
}
