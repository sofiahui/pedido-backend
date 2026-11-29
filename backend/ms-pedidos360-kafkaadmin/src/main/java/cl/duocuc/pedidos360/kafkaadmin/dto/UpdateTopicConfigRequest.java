package cl.duocuc.pedidos360.kafkaadmin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Solo se modifican los valores que vengan informados. */
public record UpdateTopicConfigRequest(
        @Min(value = 60000, message = "retentionMs debe ser al menos 60000 (1 minuto)")
        Long retentionMs,
        @Pattern(regexp = Names.CLEANUP, message = Names.CLEANUP_MESSAGE)
        String cleanupPolicy,
        @Min(value = 1, message = "minInsyncReplicas debe ser al menos 1")
        Integer minInsyncReplicas) {
}
