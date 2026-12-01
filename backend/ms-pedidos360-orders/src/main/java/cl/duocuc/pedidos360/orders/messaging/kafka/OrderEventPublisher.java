package cl.duocuc.pedidos360.orders.messaging.kafka;

import cl.duocuc.pedidos360.orders.events.AuditEvent;
import cl.duocuc.pedidos360.orders.events.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Productor Kafka de orders. Publica de forma asíncrona: si Kafka falla, solo queda en el log y el
 * pedido no se ve afectado.
 */
@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaTopicsProperties topics;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate, KafkaTopicsProperties topics) {
        this.kafkaTemplate = kafkaTemplate;
        this.topics = topics;
    }

    /** Clave = orderId: conserva el orden de los eventos de un mismo pedido. */
    public void publish(OrderEvent event) {
        send(topics.ordersEvents().name(), String.valueOf(event.orderId()), event, event.eventType());
    }

    /**
     * Clave = pedido + acción. El tópico es compactado: con una clave solo por pedido la compactación
     * borraría el historial y dejaría únicamente el último evento.
     */
    public void publish(AuditEvent event) {
        send(topics.auditTimeline().name(), event.entityId() + ":" + event.action(), event, event.action());
    }

    private void send(String topic, String key, Object event, String type) {
        try {
            kafkaTemplate.send(topic, key, event).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("No se pudo publicar {} en {} (clave={}): {}", type, topic, key, error.getMessage());
                } else {
                    log.info("Evento {} publicado en {} (clave={}, particion={}, offset={})", type, topic, key,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (Exception e) {
            log.error("No se pudo publicar {} en {} (clave={}): {}", type, topic, key, e.getMessage());
        }
    }
}
