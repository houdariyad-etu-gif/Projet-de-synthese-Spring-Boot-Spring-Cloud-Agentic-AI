#!/usr/bin/env bash
# Relance notification-service seul (voir logs/notification.log).
set -u
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; cd "$ROOT"
mkdir -p logs
if [ -f .env ]; then set -a; . ./.env; set +a; fi
java -jar notification-service/target/notification-service-0.0.1-SNAPSHOT.jar > logs/notification.log 2>&1 &
echo $! > logs/notification.pid
echo "notification-service relance (pid $!), attente du port 8061..."
for i in $(seq 1 60); do
  if curl -s -o /dev/null --max-time 2 http://localhost:8061/actuator/health; then echo "notification-service pret"; exit 0; fi
  sleep 2
done
echo "AVERTISSEMENT : port 8061 non pret apres 120s (voir logs/notification.log)"
