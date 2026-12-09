#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

if ! docker info --format '{{.ServerVersion}}' >/dev/null; then
  echo "Docker недоступен. Запустите Docker Desktop и повторите команду в локальном терминале." >&2
  exit 1
fi

BROWSER=chrome scripts/pull-browser-images.sh
docker compose up -d

runner_name="openmrs-visit-ui-tests-$$"
docker compose run --rm --no-deps --name "$runner_name" tests bash -euc '
  proxy_host="$1"
  scripts/wait-for-stand.sh http://gateway/openmrs/ws/rest/v1/session 1500
  curl --fail --silent --show-error --retry 10 --retry-connrefused \
    --retry-max-time 60 --max-time 5 http://selenoid:4444/status >/dev/null

  exec mvn -B test -Pui \
    "-Dtest=ClinicJourneyUiTest#clinicJourneyInChrome,VitalsSaveErrorTest" \
    -Dserver=http://gateway:80 \
    -Ddb.url=jdbc:mariadb://db:3306/openmrs \
    -DuiRemote=http://selenoid:4444/wd/hub \
    -DuiProxyHost="$proxy_host" \
    -DuiProxyGatewayHost=gateway \
    -Dbrowser=chrome
' bash "$runner_name"
