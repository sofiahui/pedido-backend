package cl.duocuc.pedidos360.kafkaadmin.dto;

public final class Names {

    /** Caracteres que Kafka admite en nombres de tópicos (máximo 249). */
    public static final String TOPIC = "^(?!\\.{1,2}$)[A-Za-z0-9._-]{1,249}$";
    public static final String TOPIC_MESSAGE = "solo puede contener letras, números, punto, guion y guion bajo (máximo 249)";
    public static final String CLEANUP = "^(delete|compact|compact,delete)$";
    public static final String CLEANUP_MESSAGE = "cleanupPolicy debe ser delete, compact o compact,delete";

    private Names() {
    }
}
