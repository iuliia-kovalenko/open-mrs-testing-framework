#!/usr/bin/env bash
# Скачать образ браузера для Selenoid: Selenoid запускает только уже скачанные образы.
# Использование: BROWSER=chrome scripts/pull-browser-images.sh (по умолчанию chrome). Нужен jq.
set -euo pipefail
ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
BROWSER="${BROWSER:-chrome}"
image=$(jq -er --arg browser "$BROWSER" \
  '.[$browser] as $b | $b.versions[$b.default].image // empty' \
  "$ROOT_DIR/config/browsers.json")
if ! docker image inspect "$image" >/dev/null 2>&1; then
  docker pull "$image"
fi
