# Kafka de Pedidos360: 3 Zookeeper + 3 brokers + Kafka UI

| Archivo | Para qué sirve |
|---|---|
| `docker-compose.yml` | `zookeeper1-3`, `kafka1-3` y `kafka-init` (crea los tópicos) |
| `ui/docker-compose.yml` | Kafka UI en el puerto 8085 (usa la red del clúster) |
| `create-topics.sh` | Particiones, réplicas, retención y cleanup policy de cada tópico |
| `.env.example` | `KAFKA_HOST`: dirección con la que los servicios llegan a los brokers |

## Levantar

```bash
cd infra/kafka
cp .env.example .env
docker compose up -d
docker compose -f ui/docker-compose.yml up -d
docker compose ps
```

Kafka UI: http://localhost:8085. Brokers para los microservicios: `localhost:19092,localhost:29092,localhost:39092`.

Memoria: el clúster usa cerca de 2,5 GB.

## Tópicos

| Tópico | Particiones | Réplicas | min ISR | cleanup.policy | Retención |
|---|---|---|---|---|---|
| `orders.events` | 3 | 3 | 2 | delete | 7 días |
| `audit.timeline` | 3 | 3 | 2 | compact,delete | 30 días |
| `orders.events.DLT` | 3 | 3 | 2 | delete | 14 días |
| `audit.timeline.DLT` | 3 | 3 | 2 | delete | 14 días |

## Comandos para la demostración

```bash
# Roles del ensemble Zookeeper (1 leader, 2 follower)
for z in zookeeper1 zookeeper2 zookeeper3; do docker exec $z bash -c "echo srvr | nc localhost 2181 | grep Mode"; done

# Líder, réplicas e ISR por partición
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic orders.events

# Consumer groups, offsets y lag
docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --list
docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --describe --group report-service

# Tolerancia a fallos
docker stop kafka2     # cambia el líder, ISR queda en 2 y se puede seguir escribiendo
docker start kafka2    # vuelve a sincronizarse

# Publicar a mano (sirve para provocar errores)
docker exec -it kafka1 kafka-console-producer --bootstrap-server kafka1:9092 --topic orders.events
```

## En AWS EC2

No se ha ejecutado en la cuenta del equipo; hay que hacerlo y capturar la evidencia.

1. Instancia `t3.large` (8 GB) recomendada; con 4 GB queda muy justo.
2. Security Group: 22 (solo tu IP), 19092/29092/39092 (solo el grupo de los microservicios) y 8085 (solo tu IP: **Kafka UI no tiene login**).
3. Instalar Docker (ver `infra/mq/README.md`), clonar el repositorio y en `.env` poner `KAFKA_HOST=<IP privada o pública de la instancia>`.
4. `docker compose up -d` y luego el compose de `ui/`.
5. En los microservicios definir `KAFKA_BOOTSTRAP_SERVERS=<ip>:19092,<ip>:29092,<ip>:39092`.

Si cambias `KAFKA_HOST` después de crear los contenedores: `docker compose up -d --force-recreate`.

## Limitaciones

- Los 6 contenedores corren en una sola máquina: se tolera la caída de un broker o de un Zookeeper, no la de la instancia.
- Con 2 brokers caídos no se puede escribir (`min.insync.replicas=2`), que es lo buscado para no perder datos.
- Sin cifrado ni autenticación entre clientes y brokers (`PLAINTEXT`): solo para este proyecto.
