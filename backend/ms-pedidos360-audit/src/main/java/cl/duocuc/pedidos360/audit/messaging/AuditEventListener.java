package cl.duocuc.pedidos360.audit.messaging;

import cl.duocuc.pedidos360.audit.events.AuditEvent;
import cl.duocuc.pedidos360.audit.service.AuditEventService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Infraestructura de mensajería: recibe el evento y lo entrega al servicio de dominio. */
@Component
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditEventService service;

    public AuditEventListener(AuditEventService service) {
        this.service = service;
    }

    @KafkaListener(topics = "${app.kafka.topic}")
    public void onEvent(ConsumerRecord<String, AuditEvent> record) {
        AuditEvent event = record.value();
        boolean stored = service.register(event, record.partition(), record.offset());
        log.info("{} (clave={}, particion={}, offset={}, hilo={})",
                stored ? "Evento procesado" : "Evento duplicado ignorado",
                record.key(), record.partition(), record.offset(), Thread.currentThread().getName());
    }
}
