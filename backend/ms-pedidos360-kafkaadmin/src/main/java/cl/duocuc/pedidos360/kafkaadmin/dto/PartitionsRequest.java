package cl.duocuc.pedidos360.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PartitionsRequest(
        @NotNull(message = "partitions es obligatorio")
        @Min(value = 1, message = "partitions debe ser al menos 1")
        @Max(value = 50, message = "partitions no puede superar 50")
        Integer partitions) {
}
