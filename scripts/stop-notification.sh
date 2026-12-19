#!/usr/bin/env bash
# Arrete uniquement notification-service (test : decision pendant l'arret du consommateur).
set -u
PID=$(netstat -ano 2>/dev/null | grep -E ":8061 .*LISTENING" | awk '{print $5}' | head -1)
if [ -z "$PID" ]; then echo "notification-service n'ecoute pas sur 8061"; exit 0; fi
MSYS2_ARG_CONV_EXCL='*' taskkill /PID "$PID" /F > /dev/null && echo "notification-service arrete (pid $PID)"
