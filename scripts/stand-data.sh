#!/usr/bin/env bash
# Сохранить или восстановить данные стенда: тома с базой (db-data) и данными OpenMRS (openmrs-data).
# CI кладёт их в кеш после первого запуска стенда: с готовой базой стенд поднимается за несколько минут,
# а не создаёт базу заново (10–20 минут).
# Использование (из корня проекта):
#   scripts/stand-data.sh save <папка>     — тома → <папка>/<том>.tar
#   scripts/stand-data.sh restore <папка>  — <папка>/<том>.tar → тома; данные в томах заменяются
# В обоих случаях backend и db должны быть остановлены: копия работающей базы может оказаться неполной.
set -euo pipefail
ACTION="${1:?save или restore}"
DIR="${2:?папка для архивов}"
# тома называются <имя проекта>_<том>; имя проекта — из docker-compose.yml (openmrs) или COMPOSE_PROJECT_NAME
PROJECT="${COMPOSE_PROJECT_NAME:-openmrs}"
VOLUMES=(db-data openmrs-data)
# архив создаётся и распаковывается в контейнере: тома Docker недоступны с компьютера напрямую,
# а root в контейнере сохраняет владельцев файлов (файлы базы принадлежат пользователю mysql)
TAR_IMAGE=alpine:3

if [ -n "$(docker compose ps --quiet --status running backend db)" ]; then
  echo "backend or db of project ${PROJECT} is running: stop them first (docker compose stop backend db)" >&2
  exit 1
fi

mkdir -p "$DIR"
DIR="$(cd "$DIR" && pwd)"

case "$ACTION" in
  save)
    for volume in "${VOLUMES[@]}"; do
      docker run --rm -v "${PROJECT}_${volume}:/volume:ro" -v "${DIR}:/backup" "$TAR_IMAGE" \
        tar -C /volume -cf "/backup/${volume}.tar" .
    done
    ;;
  restore)
    # тома создаёт compose (с его метками), иначе при up он предупреждает о чужих томах
    docker compose up --no-start
    for volume in "${VOLUMES[@]}"; do
      docker run --rm -v "${PROJECT}_${volume}:/volume" -v "${DIR}:/backup:ro" "$TAR_IMAGE" \
        sh -c "find /volume -mindepth 1 -delete && tar -C /volume -xf /backup/${volume}.tar"
    done
    ;;
  *)
    echo "Unknown action: $ACTION (save or restore)" >&2
    exit 1
    ;;
esac
ls -lh "$DIR"
