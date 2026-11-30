#!/usr/bin/env bash
set -euo pipefail

PRIVATE_IP=$(hostname -I | awk '{print $1}')

if [ "$(docker info --format '{{.Swarm.LocalNodeState}}')" != "active" ]; then
  docker swarm init --advertise-addr "$PRIVATE_IP"
else
  echo "Docker Swarm ya se encuentra inicializado en este nodo."
fi

echo ""
echo "=== Ejecuta el siguiente comando en tus nodos WORKER ==="
docker swarm join-token worker | grep "docker swarm join"