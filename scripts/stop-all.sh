#!/usr/bin/env bash
# Arrete les microservices lances par start-all.sh. Kafka et Keycloak restent dans Docker.
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
for pidfile in logs/*.pid; do
  [ -f "$pidfile" ] || continue
  pid="$(cat "$pidfile")"
  if kill -0 "$pid" 2>/dev/null; then
    kill "$pid" && echo "arrete $(basename "$pidfile" .pid) (pid $pid)"
  fi
  rm -f "$pidfile"
done
echo "Pour arreter Docker : docker compose stop"
