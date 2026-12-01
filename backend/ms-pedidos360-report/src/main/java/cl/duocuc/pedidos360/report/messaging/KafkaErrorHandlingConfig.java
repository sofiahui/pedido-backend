package cl.duocuc.pedidos360.report.messaging;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Política de errores del consumidor:
 * <ul>
 *   <li>Mensaje que no se puede deserializar o evento inválido: directo al Dead Letter Topic.</li>
 *   <li>Cualquier otro error (por ejemplo la base caída): reintentos con espera y luego al DLT.</li>
 * </ul>
 * En ningún caso se bloquea la partición: el offset avanza y se sigue con el siguiente mensaje.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaProperties kafkaProperties,
            @Value("${app.kafka.retry.attempts}") long attempts,
            @Value("${app.kafka.retry.interval-ms}") long intervalMs) {

        // Al DLT va el valor original: bytes si no se pudo leer, o el objeto si falló al procesarse.
        Map<Class<?>, Serializer<?>> serializers = new LinkedHashMap<>();
        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(Object.class, new JsonSerializer<>().noTypeInfo());

        DefaultKafkaProducerFactory<String, Object> producerFactory = new DefaultKafkaProducerFactory<>(
                kafkaProperties.buildProducerProperties(null),
                new StringSerializer(),
                new DelegatingByTypeSerializer(serializers, true));
        KafkaTemplate<String, Object> deadLetterTemplate = new KafkaTemplate<>(producerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(deadLetterTemplate,
                (record, error) -> new TopicPartition(record.topic() + ".DLT", record.partition()));

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(intervalMs, attempts));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        handler.setRetryListeners((record, error, attempt) -> log.warn(
                "Intento {} fallido (topico={}, particion={}, offset={}): {}",
                attempt, record.topic(), record.partition(), record.offset(), rootMessage(error)));
        return handler;
    }

    private static String rootMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage();
    }
}
