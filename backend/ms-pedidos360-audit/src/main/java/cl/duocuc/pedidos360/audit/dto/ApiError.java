package cl.duocuc.pedidos360.audit.dto;

import java.time.Instant;

public record ApiError(int status, String error, String message, Instant timestamp) {
}
