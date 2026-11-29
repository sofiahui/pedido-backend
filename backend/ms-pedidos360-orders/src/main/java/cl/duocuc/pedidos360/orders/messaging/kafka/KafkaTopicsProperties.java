package cl.duocuc.pedidos360.orders.messaging.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Parámetros de administración de los tópicos, leídos desde application.yml (prefijo app.kafka). */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaTopicsProperties(Topic ordersEvents, Topic auditTimeline) {

    public record Topic(
            String name,
            int partitions,
            short replicas,
            int minInsyncReplicas,
            String cleanupPolicy,
            Duration retention) {
    }
}
