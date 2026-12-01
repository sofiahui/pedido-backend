package cl.duocuc.pedidos360.report.messaging;

/** El evento llegó bien formado pero le faltan datos: reintentarlo no lo arreglaría. */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message) {
        super(message);
    }
}
