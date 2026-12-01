package cl.duocuc.pedidos360.kafkaadmin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Tópicos del sistema que el administrador no deja eliminar. */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(List<String> protectedTopics) {

    public AdminProperties {
        protectedTopics = protectedTopics == null ? List.of() : List.copyOf(protectedTopics);
    }

    public boolean isProtected(String topic) {
        return topic.startsWith("__") || protectedTopics.contains(topic);
    }
}
