#!/usr/bin/env bash
set -euo pipefail

if [ ! -f .env ]; then
  echo "ERROR: Falta el archivo .env en la raíz del proyecto."
  exit 1
fi

set -a
source .env
set +a

docker stack deploy -c docker-stack.yml eventpass
docker stack services eventpass