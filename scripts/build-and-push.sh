#!/usr/bin/env bash
set -euo pipefail

DOCKER_USER="${DOCKER_USER:?Define la variable DOCKER_USER antes de ejecutar}"

declare -A SERVICES=(
  ["eventpass_apigateway"]="eventpass-apigateway"
  ["eventpass_eventos"]="eventpass-eventos"
  ["eventpass_orders"]="eventpass-orders"
  ["eventpass_payment"]="eventpass-payment"
  ["eventpass_ticket"]="eventpass-ticket"
  ["eventpass_users"]="eventpass-users"
)

for dir in "${!SERVICES[@]}"; do
  image="${DOCKER_USER}/${SERVICES[$dir]}:latest"
  echo ">>> Construyendo y subiendo $image desde $dir..."
  docker build -t "$image" "./$dir"
  docker push "$image"
done

echo "Todas las imágenes fueron publicadas en Docker Hub."