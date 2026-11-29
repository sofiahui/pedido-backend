#!/usr/bin/env bash
# Crea los tópicos de Pedidos360. Es idempotente: si ya existen no los modifica.
set -euo pipefail

BOOTSTRAP="kafka1:9092,kafka2:9092,kafka3:9092"
DAY_MS=86400000

create() {
  local topic="$1"; shift
  kafka-topics --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
    --topic "$topic" --partitions 3 --replication-factor 3 --config min.insync.replicas=2 "$@"
}

# Eventos de negocio de pedidos (fuente para reportería). Se borran a los 7 días.
create orders.events --config cleanup.policy=delete --config retention.ms=$((7 * DAY_MS))

# Línea de tiempo de auditoría (quién / qué / cuándo / desde dónde). Compacta y borra a los 30 días.
create audit.timeline --config cleanup.policy=compact,delete --config retention.ms=$((30 * DAY_MS))

# Dead Letter Topics, uno por consumidor. Se conservan 14 días para revisarlos.
create orders.events.DLT --config cleanup.policy=delete --config retention.ms=$((14 * DAY_MS))
create audit.timeline.DLT --config cleanup.policy=delete --config retention.ms=$((14 * DAY_MS))

echo "[kafka-init] tópicos:"
kafka-topics --bootstrap-server "$BOOTSTRAP" --describe
echo "[kafka-init] listo"
