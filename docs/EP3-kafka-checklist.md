# Checklist entrega Kafka (EP5 encargo y EP6 presentación)

## EP5: pauta del código

| Indicador | Peso | Dónde está |
|---|---|---|
| Configuración del cliente Kafka | 12 | `application.yml` de orders (productor), report y audit (consumidor): bootstrap servers, serializadores, `acks`, idempotencia, group id, `max-poll-records`, asignación cooperativa |
| Productores y consumidores con DTO en dos tópicos | 12 | `OrderEvent` y `AuditEvent`; `OrderEventPublisher` (orders), `OrderEventListener` (report), `AuditEventListener` (audit) |
| Microservicio administrador | 6 | `ms-pedidos360-kafkaadmin` (:8086), `KafkaAdminService` |
| Productores correctos | 14 | `OrderEventPublisher`, `OrderEventFactory`; publican después del commit |
| Consumidores con `@KafkaListener` y lógica separada | 14 | Listener en `messaging/`, lógica en `service/` |
| Manejo de errores | 12 | `KafkaErrorHandlingConfig` (3 reintentos, DLT), validación, `DeadLetterTopicListener`, idempotencia por `eventId` |
| Retención, cleanup, particiones, réplicas | 12 | `infra/kafka/create-topics.sh` y `app.kafka.*` en orders (`KafkaTopicsConfig`) |
| Consumer groups | 12 | `report-service`, `audit-service` y sus grupos `-dlt`; 3 consumidores por instancia |
| Administrar tópicos y grupos | 6 | API `/api/kafka/**`: crear, listar, describir, modificar, aumentar particiones, eliminar; grupos con offsets, lag, reset y borrado |
| docker-compose RabbitMQ / Kafka+Zookeeper / Kafka UI | requisito | `infra/mq/`, `infra/kafka/`, `infra/kafka/ui/` |

## Administrador de Kafka (rol Admin)

| Operación | Llamada |
|---|---|
| Brokers | `GET /api/kafka/cluster` |
| Listar / describir tópicos | `GET /api/kafka/topics`, `GET /api/kafka/topics/{nombre}` |
| Crear | `POST /api/kafka/topics` `{"name":"demo","partitions":3,"replicationFactor":3,"retentionMs":3600000,"cleanupPolicy":"delete","minInsyncReplicas":2}` |
| Modificar configuración | `PATCH /api/kafka/topics/demo/config` `{"retentionMs":7200000}` |
| Aumentar particiones | `PATCH /api/kafka/topics/demo/partitions` `{"partitions":6}` |
| Eliminar | `DELETE /api/kafka/topics/demo` (los del sistema responden 409) |
| Grupos | `GET /api/kafka/groups`, `GET /api/kafka/groups/report-service` |
| Mover offsets (grupo detenido) | `POST /api/kafka/groups/report-service/reset` `{"topic":"orders.events","to":"earliest"}` |

## Lo que falta fuera del código (solo el equipo)

- Desplegar en AWS: clúster Kafka y/o RabbitMQ con docker-compose, y los microservicios (incluidos report, audit y kafkaadmin).
- API Gateway: rutas `/api/report/{proxy+}`, `/api/audit/{proxy+}`, `/api/kafka/{proxy+}` y `/api/admin/{proxy+}` con el mismo JWT Authorizer.
- Variables del BFF: `REPORT_SERVICE_URL`, `AUDIT_SERVICE_URL`, `KAFKAADMIN_SERVICE_URL`.
- Usuarios de prueba con rol `Admin` y `Auditor` en el tenant.
- Crear las bases `pedidos360_report` y `pedidos360_audit` en la base de datos cloud (`infra/db/init/01-databases.sql`).

## No probado

- Nada en AWS.
- Las pantallas de reportes y auditoría con un usuario real de Azure (compilan; los datos se verificaron en la base).
- El administrador de Kafka con un token real (probado con pruebas automáticas y contra el clúster a nivel de servicio).
