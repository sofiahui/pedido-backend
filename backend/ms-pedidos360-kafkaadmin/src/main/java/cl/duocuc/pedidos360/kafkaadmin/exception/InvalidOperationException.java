package cl.duocuc.pedidos360.kafkaadmin.exception;

/** Los datos están bien formados pero Kafka no permite la operación (HTTP 400). */
public class InvalidOperationException extends RuntimeException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
