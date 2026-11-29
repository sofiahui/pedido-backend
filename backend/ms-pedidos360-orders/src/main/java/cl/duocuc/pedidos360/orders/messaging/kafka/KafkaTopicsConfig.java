package cl.duocuc.pedidos360.orders.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declara los tópicos que orders produce, con sus particiones, réplicas y retención.
 * Spring los crea al arrancar si no existen (si ya existen no los cambia).
 */
@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaTopicsConfig {

    @Bean
    public NewTopic ordersEventsTopic(KafkaTopicsProperties props) {
        return build(props.ordersEvents());
    }

    @Bean
    public NewTopic auditTimelineTopic(KafkaTopicsProperties props) {
        return build(props.auditTimeline());
    }

    private NewTopic build(KafkaTopicsProperties.Topic topic) {
        return TopicBuilder.name(topic.name())
                .partitions(topic.partitions())
                .replicas(topic.replicas())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(topic.minInsyncReplicas()))
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, topic.cleanupPolicy())
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(topic.retention().toMillis()))
                .build();
    }
}
