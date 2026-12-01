package cl.duocuc.pedidos360.report.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Deja en el log cada mensaje que terminó en el Dead Letter Topic, con su origen y el motivo. */
@Component
public class DeadLetterTopicListener {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterTopicListener.class);

    @KafkaListener(
            topics = "${app.kafka.topic}.DLT",
            groupId = "${spring.kafka.consumer.group-id}-dlt",
            concurrency = "1",
            properties = "value.deserializer=org.apache.kafka.common.serialization.StringDeserializer")
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        log.error("[DLT] Mensaje no procesado: topicoOrigen={}, particion={}, offset={}, motivo={}, clave={}, payload={}",
                header(record, KafkaHeaders.DLT_ORIGINAL_TOPIC),
                record.partition(),
                record.offset(),
                header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE),
                record.key(),
                record.value());
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        var header = record.headers().lastHeader(name);
        return header == null ? "desconocido" : new String(header.value(), StandardCharsets.UTF_8);
    }
}
