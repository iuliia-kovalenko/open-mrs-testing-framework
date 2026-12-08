#!/usr/bin/env bash
# Сообщение в Telegram об итогах прогона CI: статус, тесты, покрытие API и ссылки на прогон, Allure и отчёт о покрытии.
# Значения передаёт job notify из .github/workflows/tests.yml через переменные окружения.
# Без TELEGRAM_BOT_TOKEN или TELEGRAM_CHAT_ID сообщение только печатается — так скрипт можно проверить локально.
set -euo pipefail

# Telegram разбирает сообщение как HTML: в названии PR, ветке и тексте коммита экранируются &, < и >
escape() {
  sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g' <<< "$1"
}

mark() {
  if [ "$1" = success ]; then echo "✅"; else echo "❌"; fi
}

case "${EVENT_NAME:-}" in
  pull_request) trigger="PR #${PR_NUMBER:-}: ${PR_TITLE:-}" ;;
  # из сообщения коммита — только первая строка
  push) trigger="Коммит: ${COMMIT_MESSAGE%%$'\n'*}" ;;
  *) trigger="Ручной запуск" ;;
esac

if [ "${RESULT:-}" = success ]; then title="✅ Прогон прошёл"; else title="❌ Прогон упал"; fi

# итоги тестов есть, только если стенд поднялся и тесты запускались
if [ -n "${PASSED:-}" ]; then
  if [ "${FAILED:-0}" = 0 ]; then tests_mark="✅"; else tests_mark="❌"; fi
  tests="${tests_mark} пройдено ${PASSED}, упало ${FAILED}, пропущено ${SKIPPED}"
else
  tests="не запускались"
fi

if [ -n "${COVERAGE:-}" ]; then
  coverage="$(mark "${COVERAGE_GATE:-}") ${COVERAGE}"
  if [ "${COVERAGE_GATE:-}" != success ]; then coverage="${coverage}, ниже порога"; fi
else
  coverage="нет отчёта"
fi

# отчёты на GitHub Pages публикуются только из release-веток и main; для PR они в артефактах прогона
links="<a href=\"${RUN_URL}\">Прогон</a>"
if [ "${PUBLISH_RESULT:-}" = success ]; then
  links="${links} · <a href=\"${PAGES_URL}/allure/${RUN_NUMBER}/\">Allure</a> · <a href=\"${PAGES_URL}/coverage/\">Покрытие API</a>"
elif [ -n "${PASSED:-}" ]; then
  links="${links} · Allure и покрытие API: <a href=\"${RUN_URL}#artifacts\">артефакты прогона</a>"
fi

text="<b>${title}</b>
${REPOSITORY} · <code>$(escape "${BRANCH:-}")</code>
$(escape "$trigger") · $(escape "${ACTOR:-}")

Сборка и Checkstyle: $(mark "${BUILD_RESULT:-}")
Тесты: ${tests}
Покрытие API: ${coverage}

${links}"

echo "$text"

if [ -z "${TELEGRAM_BOT_TOKEN:-}" ] || [ -z "${TELEGRAM_CHAT_ID:-}" ]; then
  echo "::notice::Секреты TELEGRAM_BOT_TOKEN и TELEGRAM_CHAT_ID не заданы, сообщение не отправлено"
  exit 0
fi

# TELEGRAM_THREAD_ID — тема группы с темами (форума); не задан — сообщение уходит в общую тему (General)
payload=$(jq -n --arg chat_id "$TELEGRAM_CHAT_ID" --arg thread_id "${TELEGRAM_THREAD_ID:-}" --arg text "$text" \
  '{chat_id: $chat_id, text: $text, parse_mode: "HTML", link_preview_options: {is_disabled: true}}
  + if $thread_id == "" then {} else {message_thread_id: ($thread_id | tonumber)} end')
# ответ Telegram при ошибке печатается: в нём причина (неверный токен, бот не добавлен в чат)
if ! response=$(curl -sS --fail-with-body -H 'Content-Type: application/json' -d "$payload" \
    "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/sendMessage"); then
  echo "Telegram не принял сообщение: ${response}" >&2
  exit 1
fi
echo "Сообщение отправлено в Telegram"
