package cl.duocuc.pedidos360.kafkaadmin.exception;

/** La cola o el exchange indicado no existe en Kafka (HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
