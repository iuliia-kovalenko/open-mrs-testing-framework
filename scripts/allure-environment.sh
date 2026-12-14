#!/usr/bin/env bash
# Окружение прогона для виджета Environment отчёта Allure: файл environment.properties в папке результатов.
# Версии OpenMRS и модулей берутся из API стенда, образы — из docker-compose.yml, браузеры — из config/browsers.json.
# Запускать после тестов, пока стенд поднят: scripts/allure-environment.sh [папка результатов Allure]
set -uo pipefail
DIR="${1:-target/allure-results}"
CONFIG=src/main/resources/config.properties

prop() { grep -m1 "^$1=" "$2" | cut -d= -f2-; }

# GET к API стенда под admin. Логин и пароль передаются curl через stdin, а не в аргументах команды
api() {
  curl -sf --max-time 10 -K - "$(prop server "$CONFIG")$(prop apiVersion "$CONFIG")/$1" \
    <<< "user = \"$(prop admin.username "$CONFIG"):$(prop admin.password "$CONFIG")\""
}

# Версия модуля OpenMRS по его id (как в GET /module)
module() { api "module/$1?v=custom:(version)" | jq -r '.version // "unavailable"' || echo unavailable; }

# Образ сервиса из docker-compose.yml (config --images добавил бы и образы зависимостей сервиса)
image_ref() { docker compose config --format json | jq -r ".services[\"$1\"].image"; }

# Образ сервиса стенда: тег, дата сборки и начало digest (по ним видно, какая именно сборка тега qa)
image() {
  local ref digest created
  ref=$(image_ref "$1")
  digest=$(docker image inspect --format '{{index .RepoDigests 0}}' "$ref" 2>/dev/null) || { echo "$ref"; return; }
  digest=${digest#*@}
  created=$(docker image inspect --format '{{.Created}}' "$ref")
  echo "${ref}, built ${created:0:10}, ${digest:0:19}"
}

# ОС машины, где идут тесты; в CI к ней добавляется версия образа раннера GitHub (переменная ImageVersion раннера)
os_name() {
  if [ -f /etc/os-release ]; then
    (. /etc/os-release && echo "$PRETTY_NAME")
  elif command -v sw_vers > /dev/null; then
    echo "$(sw_vers -productName) $(sw_vers -productVersion)"
  else
    uname -sr
  fi
}

PLATFORM=$(api systeminformation | jq -r '.systemInfo["SystemInfo.title.openmrsInformation"]["SystemInfo.OpenMRSInstallation.openmrsVersion"] // "unavailable"' | tr -s ' ' || echo unavailable)
BROWSERS="$(jq -r 'to_entries | sort_by(.key) | map("\(.key) \(.value.default)") | join(", ")' config/browsers.json) (Selenoid, Linux containers)"
THREADS=$(prop junit.jupiter.execution.parallel.config.fixed.parallelism src/test/resources/junit-platform.properties)
JAVA=$(java -XshowSettings:properties -version 2>&1 | awk -F' = ' '/java.runtime.version/ {v=$2} /java.vendor =/ {n=$2} END {print v " (" n ")"}')

mkdir -p "$DIR"
# В ключах .properties пробел экранируется: «OpenMRS\ Platform» в отчёте показывается как «OpenMRS Platform»
cat > "$DIR/environment.properties" <<EOF
OpenMRS\ Platform=${PLATFORM}
REST\ module=$(module webservices.rest)
Appointments\ module=$(module appointments)
ID\ Generation\ module=$(module idgen)
Backend\ image=$(image backend)
Frontend\ image=$(image frontend)
Gateway\ image=$(image gateway)
Database=$(image_ref db)
Browsers=${BROWSERS}
Threads=${THREADS}
Java=${JAVA}
OS=$(os_name)${ImageVersion:+ (GitHub runner image ${ImageVersion})}
Branch=${GITHUB_HEAD_REF:-${GITHUB_REF_NAME:-$(git rev-parse --abbrev-ref HEAD)}}
Commit=$(git rev-parse --short HEAD)
EOF
cat "$DIR/environment.properties"
