package cl.duocuc.pedidos360.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateTopicRequest(
        @NotBlank(message = "name es obligatorio")
        @Pattern(regexp = Names.TOPIC, message = "name " + Names.TOPIC_MESSAGE)
        String name,
        @NotNull(message = "partitions es obligatorio")
        @Min(value = 1, message = "partitions debe ser al menos 1")
        @Max(value = 50, message = "partitions no puede superar 50")
        Integer partitions,
        @NotNull(message = "replicationFactor es obligatorio")
        @Min(value = 1, message = "replicationFactor debe ser al menos 1")
        @Max(value = 5, message = "replicationFactor no puede superar 5")
        Short replicationFactor,
        @Min(value = 60000, message = "retentionMs debe ser al menos 60000 (1 minuto)")
        Long retentionMs,
        @Pattern(regexp = Names.CLEANUP, message = Names.CLEANUP_MESSAGE)
        String cleanupPolicy,
        @Min(value = 1, message = "minInsyncReplicas debe ser al menos 1")
        Integer minInsyncReplicas) {
}
