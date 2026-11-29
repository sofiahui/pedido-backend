package cl.duocuc.pedidos360.report.messaging;

import cl.duocuc.pedidos360.report.events.OrderEvent;
import cl.duocuc.pedidos360.report.service.OrderEventService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Infraestructura de mensajería: recibe el evento y lo entrega al servicio de dominio. */
@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final OrderEventService service;

    public OrderEventListener(OrderEventService service) {
        this.service = service;
    }

    @KafkaListener(topics = "${app.kafka.topic}")
    public void onEvent(ConsumerRecord<String, OrderEvent> record) {
        OrderEvent event = record.value();
        boolean stored = service.register(event, record.partition(), record.offset());
        log.info("{} (clave={}, particion={}, offset={}, hilo={})",
                stored ? "Evento procesado" : "Evento duplicado ignorado",
                record.key(), record.partition(), record.offset(), Thread.currentThread().getName());
    }
}
