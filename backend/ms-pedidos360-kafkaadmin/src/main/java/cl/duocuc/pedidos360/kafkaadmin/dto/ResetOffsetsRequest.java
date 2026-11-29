package cl.duocuc.pedidos360.kafkaadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetOffsetsRequest(
        @NotBlank(message = "topic es obligatorio")
        @Pattern(regexp = Names.TOPIC, message = "topic " + Names.TOPIC_MESSAGE)
        String topic,
        @NotBlank(message = "to es obligatorio")
        @Pattern(regexp = "^(earliest|latest)$", message = "to debe ser earliest o latest")
        String to) {
}
