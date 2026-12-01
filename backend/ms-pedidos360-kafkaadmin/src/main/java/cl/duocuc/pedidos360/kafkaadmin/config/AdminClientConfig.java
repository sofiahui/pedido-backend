package cl.duocuc.pedidos360.kafkaadmin.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminClientConfig {

    @Bean(destroyMethod = "close")
    public AdminClient adminClient(KafkaProperties properties) {
        return AdminClient.create(properties.buildAdminProperties(null));
    }
}
