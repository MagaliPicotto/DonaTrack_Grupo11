#!/usr/bin/env bash
# Seed completo de DonaTrack (en la EC2 o en una PC con el stack levantado). BORRA los datos de negocio:
# donaciones, entidades, donantes, misiones, rankings, notificaciones, camiones, rutas, entregas, fotos y los usuarios
# de Keycloak que no son los de prueba. Después carga todo como si el sistema hubiera arrancado tres meses atrás.
#
#   ./seed/correr.sh
#
# Mientras corre se apagan notificaciones y n8n: el seed asigna y entrega cientos de donaciones y no tiene que mandar
# mails ni publicar en Instagram. Los avisos que quedan en la cola se descartan antes de volver a prenderlos.
set -euo pipefail
cd "$(dirname "$0")/.."

esperar_sano() {
  for servicio in "$@"; do
    for _ in $(seq 1 60); do
      estado=$(docker inspect -f '{{.State.Health.Status}}' "$servicio" 2>/dev/null || echo "?")
      [ "$estado" = "healthy" ] && break
      sleep 5
    done
    echo "$servicio: ${estado}"
  done
}

docker compose stop servicio-notificaciones n8n
docker compose --profile seed build seed
docker compose --profile seed run --rm seed borrar
# Donaciones vuelve a cargar al arrancar el catálogo, los donantes y entidades de ejemplo y vincula los usuarios de
# prueba de Keycloak (donante@ y entidad@).
docker compose restart servicio-donaciones
esperar_sano servicio-donaciones servicio-incentivos servicio-logistica broker servicio-autenticacion
docker compose --profile seed run --rm seed cargar
docker compose exec -T rabbitmq rabbitmqctl purge_queue cola_notificaciones || true
docker compose start servicio-notificaciones n8n
