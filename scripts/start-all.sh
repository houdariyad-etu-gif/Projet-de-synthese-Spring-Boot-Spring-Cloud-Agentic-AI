#!/usr/bin/env bash
# Demarre l'infrastructure Docker puis tous les microservices EBank.
# Usage : bash scripts/start-all.sh (depuis la racine du projet)
set -u
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
mkdir -p logs
if [ -f .env ]; then set -a; . ./.env; set +a; fi

echo "== Docker : Kafka + Keycloak =="
docker compose up -d

wait_port() {
  for i in $(seq 1 90); do
    if curl -s -o /dev/null --max-time 2 "http://localhost:$1/actuator/health"; then return 0; fi
    sleep 2
  done
  echo "AVERTISSEMENT : port $1 non pret apres 180s"
}

start() {
  name="$1"; jar="$2"
  if [ -f "logs/$name.pid" ] && kill -0 "$(cat logs/$name.pid)" 2>/dev/null; then
    echo "$name deja lance"; return 0
  fi
  if [ ! -f "$jar" ]; then echo "JAR absent : $jar (lancer mvn -DskipTests package)"; return 1; fi
  java -jar "$jar" > "logs/$name.log" 2>&1 &
  echo $! > "logs/$name.pid"
  echo "$name lance (pid $!)"
}

start discovery discovery-service/target/discovery-service-0.0.1-SNAPSHOT.jar
wait_port 8761
start customer customer-service/target/customer-service-0.0.1-SNAPSHOT.jar
start ebank ebank-service/target/ebank-service-0.0.1-SNAPSHOT.jar
start credit credit-service/target/credit-service-0.0.1-SNAPSHOT.jar
start notification notification-service/target/notification-service-0.0.1-SNAPSHOT.jar
start audit audit-service/target/audit-service-0.0.1-SNAPSHOT.jar
for p in 8056 8059 8060 8061 8062; do wait_port $p; done
start gateway gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar
wait_port 9999
if [ -n "${TELEGRAM_BOT_TOKEN:-}" ]; then
  start bot ebank-bot/target/ebank-bot-0.0.1-SNAPSHOT.jar
else
  echo "TELEGRAM_BOT_TOKEN absent : ebank-bot non lance (le serveur MCP de credit-service reste actif)."
fi
echo "== Services prets. Logs dans logs/. Angular : cd angular-front && npm start =="
