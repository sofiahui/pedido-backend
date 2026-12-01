package cl.duocuc.pedidos360.report.repository;

import cl.duocuc.pedidos360.report.domain.OrderEventRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderEventRepository extends JpaRepository<OrderEventRecord, String> {

    List<OrderEventRecord> findAllByOrderByOccurredAtAsc();

    List<OrderEventRecord> findTop20ByOrderByOccurredAtDesc();
}
