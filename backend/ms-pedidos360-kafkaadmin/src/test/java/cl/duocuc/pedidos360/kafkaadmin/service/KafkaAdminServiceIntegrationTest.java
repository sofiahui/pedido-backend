package cl.duocuc.pedidos360.kafkaadmin.service;

import cl.duocuc.pedidos360.kafkaadmin.config.AdminProperties;
import cl.duocuc.pedidos360.kafkaadmin.dto.CreateTopicRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duocuc.pedidos360.kafkaadmin.exception.InvalidOperationException;
import cl.duocuc.pedidos360.kafkaadmin.exception.ResourceConflictException;
import cl.duocuc.pedidos360.kafkaadmin.exception.ResourceNotFoundException;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Prueba contra el clúster real; se omite si no hay brokers disponibles. */
class KafkaAdminServiceIntegrationTest {

    private AdminClient client;
    private KafkaAdminService service;
    private String topic;

    @BeforeEach
    void setUp() {
        String servers = System.getenv().getOrDefault("KAFKA_BOOTSTRAP_SERVERS", "localhost:19092,localhost:29092,localhost:39092");
        client = AdminClient.create(Map.<String, Object>of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, servers,
                AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 10000,
                AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 12000));
        boolean available;
        try {
            available = client.describeCluster().nodes().get(4, TimeUnit.SECONDS).size() >= 3;
        } catch (Exception e) {
            available = false;
        }
        assumeTrue(available, "No hay un clúster Kafka de 3 brokers: se omite");
        service = new KafkaAdminService(client, new AdminProperties(List.of("orders.events")));
        topic = "it-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @AfterEach
    void tearDown() {
        if (topic != null) {
            client.deleteTopics(List.of(topic));
        }
        client.close();
    }

    @Test
    void creaModificaInspeccionaYEliminaUnTopico() throws InterruptedException {
        assertThat(service.cluster().brokers()).hasSize(3);

        service.createTopic(new CreateTopicRequest(topic, 3, (short) 3, 3_600_000L, "delete", 2));
        Thread.sleep(1500);
        assertThat(service.listTopics()).contains(topic);
        assertThat(service.describeTopic(topic).replicationFactor()).isEqualTo(3);
        assertThatThrownBy(() -> service.createTopic(new CreateTopicRequest(topic, 3, (short) 3, null, null, null)))
                .isInstanceOf(ResourceConflictException.class);

        service.updateConfig(topic, new UpdateTopicConfigRequest(7_200_000L, "compact,delete", null));
        Thread.sleep(1000);
        assertThat(service.describeTopic(topic).config())
                .containsEntry("retention.ms", "7200000").containsEntry("cleanup.policy", "compact,delete");

        service.addPartitions(topic, 6);
        Thread.sleep(1000);
        assertThat(service.describeTopic(topic).partitions()).isEqualTo(6);
        assertThatThrownBy(() -> service.addPartitions(topic, 2)).isInstanceOf(InvalidOperationException.class);

        service.deleteTopic(topic);
        Thread.sleep(1500);
        assertThatThrownBy(() -> service.describeTopic(topic)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.deleteTopic("orders.events")).isInstanceOf(ResourceConflictException.class);
        assertThatThrownBy(() -> service.describeGroup("no-existe-" + topic)).isInstanceOf(ResourceNotFoundException.class);
    }
}
