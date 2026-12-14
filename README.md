# Автотесты OpenMRS 3

Фреймворк автотестов для медицинской информационной системы OpenMRS 3 ([openmrs-distro-referenceapplication](https://github.com/openmrs/openmrs-distro-referenceapplication)).

## Стек

Java 21, Maven, JUnit 5, RestAssured, Selenide, Selenoid, Lombok, AssertJ, Allure, JDBC (MariaDB), Docker Compose.

## Статус

Готово: каркас фреймворка и все 11 API-кейсов приоритета P0 — AUTH-02, PAT-02, PAT-03, SRCH-02, APT-02, APT-03, VIS-02, VIS-03, VIS-05, VIS-06, E2E-02.
UI-кейсы P0: AUTH-01, PAT-01, SRCH-01, APT-01, VIS-01, VIS-04, E2E-01.
UI-кейсы P1/P2: AUTH-07, AUTH-09 (сессия в интерфейсе), PAT-18, PAT-19 (форма регистрации), APT-10, APT-16 (форма встречи), E2E-03 (сквозной сценарий в Firefox).
API-кейсы P1/P2: AUTH-03, AUTH-04, AUTH-05, AUTH-06 (вход и доступ без сессии), PAT-05, PAT-06, PAT-07, PAT-08, PAT-09, PAT-15, PAT-16, PAT-17 (данные пациента: примерный возраст, необязательные поля, необычные символы в имени, тёзки, смена фамилии, удаление), PAT-10, PAT-11, PAT-12, PAT-13, PAT-14 (проверки данных при регистрации пациента), SRCH-03, SRCH-04, SRCH-05 (поиск пациента), VIS-07, VIS-08, VIS-09, VIS-10 (проверки показателей, визитов и статусов встреч), APT-04, APT-05, APT-06, APT-07, APT-08, APT-09, APT-12, APT-13, APT-14, APT-15 (встречи).

Тесты, которые нашли дефекты продукта, отключены через `@Disabled`. После исправления дефекта аннотацию нужно снять:
- VIS-10: смена статуса встречи Cancelled → Completed возвращает 500 вместо 400;
- APT-08: встреча со временем окончания раньше времени начала создаётся (200 вместо 400);
- APT-13: встреча для удалённого пациента создаётся, а ответ 400 содержит текст исключения Java;
- APT-14: поиск встреч без даты начала возвращает 500 вместо 400;
- PAT-19: при ответе сервера 400 форма регистрации не показывает ошибку — ни у поля, ни уведомлением.

API-кейсы из тест-плана, которые не автоматизированы:
- PAT-04 (две одновременные регистрации) и APT-11 (одновременная запись двух пациентов на одно время). Для них нужны параллельные запросы из нескольких потоков внутри одного теста, а очистка данных и шаги Allure привязаны к потоку теста: созданное в других потоках не удалится и не попадёт в отчёт. К тому же зелёный прогон не доказывает отсутствие гонки — запросы могли не совпасть по времени;
- AUTH-08 (права ролей сотрудников) — ждёт согласования матрицы ролей с заказчиком;
- VIS-11 (статус Missed от задачи планировщика) — отложен: меняет общую настройку сервера `SchedulerMarksMissed`, и по тест-плану его нужно запускать изолированно.

## Устройство фреймворка

- Тест вызывает Steps, Steps передают запрос Requester-у, Requester отправляет его в OpenMRS по `Endpoint` и спецификациям (схема ниже).
- Тестовые данные случайные (`RandomModelGenerator`), UUID справочников запрашиваются у сервера.
- Предусловия задаются аннотациями над тестом (`@WithPatient`, `@WithActiveVisit`, `@WithAppointment`, `@WithUser`): данные создаются через API до теста и приходят в тест параметрами.
- Проверки — AssertJ `SoftAssertions` с шагами Allure; запрос и ответ сравниваются по правилам из `model-comparison.properties`.
- В UI-тестах каждый метод Page Object — шаг Allure с понятным названием; действия и проверки Selenide (`allure-selenide`) вложены в него, при падении шага прикладывается скриншот.
- Реакцию интерфейса на ошибки сервера проверяют через прокси Selenide (`@WithProxy`, `NetworkMocks`): прокси отвечает браузеру заданным ответом, и запрос до сервера не доходит.
- После каждого теста созданные данные удаляются полностью: визиты, приёмы, показатели и встречи — SQL-запросами, сам пациент — через API с `purge=true`. Учётные записи, созданные тестом, удаляются через API с `purge=true` вместе с их персоной.
- Сквозной сценарий E2E-02 дополнительно проверяет записи в базе через JDBC.
- Приоритет кейса задаётся тегом `@Tag("P0")`; профиль `smoke` запускает кейсы P0.
- Тесты идут параллельно (JUnit 5, по умолчанию в 4 потока): у каждого теста свои данные, а настройки Selenide задаются один раз для всех потоков. Тест с `@WithProxy` меняет общую настройку прокси, поэтому другие UI-тесты в это время не идут; API-тесты идут.

![Слои фреймворка](docs/architecture-layers.svg)

Ещё схемы: [позитивный и негативный кейс](docs/positive-negative.svg) · [жизнь одного теста](docs/test-lifecycle.svg) · [проверка двойной обёрткой](docs/double-wrapper.svg).

## Запуск

Нужны Docker, JDK 21 и Maven. Без JDK и Maven тесты можно запустить в контейнере (шаг 3).

1. Поднять стенд OpenMRS (API на порту 80, база на 3307). Первый запуск долгий: OpenMRS создаёт базу.
   ```bash
   docker compose up -d
   ```
2. Запустить кейсы P0:
   ```bash
   mvn test -Psmoke
   ```
   Тесты идут параллельно в 4 потока, настройки — `src/test/resources/junit-platform.properties`.
   Другое число потоков — `-Djunit.jupiter.execution.parallel.config.fixed.parallelism=2`,
   по очереди (для отладки) — `-Djunit.jupiter.execution.parallel.enabled=false`.
3. Или запустить те же тесты в контейнере:
   ```bash
   docker compose run --rm tests
   ```
4. Только API- или только UI-тесты: `mvn test -Papi`, `mvn test -Pui`.
   UI-тесты запускают браузер в Selenoid (поднимается вместе со стендом, `docker compose up -d`).
   Образ браузера Selenoid сам не скачивает — один раз перед первым запуском:
   ```bash
   scripts/pull-browser-images.sh
   ```
   Сессии браузеров с VNC видны в Selenoid UI: http://localhost:6567
   Если порт 4444 занят Selenoid другого проекта, остановите его до `docker compose up -d`.
   Selenoid этого проекта запускает браузеры в сети стенда, иначе браузер не найдёт адрес `gateway`.
   Браузер по умолчанию — Chrome. Сквозной сценарий в Firefox (E2E-03):
   ```bash
   mvn test -Pui -Dtest=ClinicJourneyUiTest -Dbrowser=firefox
   ```
   Тест с `@Browsers` выполняется только в указанных браузерах, в остальных он пропускается.
   Тесты с `@WithProxy` (PAT-19, APT-16): прокси работает в JVM тестов, а браузер — в контейнере Selenoid.
   По умолчанию браузер находит машину с тестами по адресу `host.docker.internal` (Docker Desktop).
   Если тесты запускаются в контейнере сети стенда, адреса задаются параметрами:
   `-DuiProxyHost=<имя контейнера с тестами> -DuiProxyGatewayHost=gateway`.
   На Linux имени `host.docker.internal` нет: `-DuiProxyHost=<адрес шлюза сети openmrs_default>`, так запускает CI.
5. Посмотреть отчёт Allure:
   ```bash
   mvn allure:serve
   ```
   Чтобы в отчёте был заполнен блок Environment (версии OpenMRS и модулей, образы стенда, браузеры, потоки, Java, ОС, ветка и коммит), перед этим, пока стенд поднят:
   ```bash
   scripts/allure-environment.sh
   ```

## Покрытие API

Покрытие считает [swagger-coverage](https://github.com/viclovsky/swagger-coverage). Фильтр RestAssured записывает каждый запрос тестов в `target/swagger-coverage-output`, а утилита сравнивает эти запросы с описанием методов `docs/api/openmrs-tested-api.yaml` (методы из тест-плана, справочники для предусловий и удаление данных после тестов).

1. Прогнать тесты, например `mvn test -Papi`. Запросы UI-тестов к API тоже записываются.
2. Собрать отчёт (из корня проекта):
   ```bash
   mvn exec:java@swagger-coverage
   ```
3. Открыть `target/swagger-coverage-report.html`. Настройки отчёта — `swagger-coverage-config.json`.

Full coverage — тесты проверили все варианты метода из описания (коды ответов, параметры), Partial coverage — только часть, Empty coverage — тесты метод не вызывали. Missed request — методы, которые тесты вызывают, но которых нет в описании.

### Порог покрытия

После отчёта CI проверяет порог покрытия (Quality Gate): если покрытие ниже порога, прогон падает. Проверяются две метрики:

- методы, которые тесты вызвали хотя бы раз (Full и Partial coverage), — порог 89%, сейчас 35 из 39 (89,7%);
- условия внутри методов: коды ответов, параметры и тело запроса из описания, — порог 50%, сейчас 116 из 231 (50,2%).

Пороги равны текущему покрытию с округлением вниз, поэтому покрытие не может снизиться незаметно. Они задаются свойствами `api.coverage.min.operations` и `api.coverage.min.conditions` в `pom.xml`. Если новые тесты подняли покрытие, порог нужно поднять. Если в `openmrs-tested-api.yaml` добавлен метод без тестов, покрытие снизится и проверка упадёт.

Проверка локально, после отчёта:

```bash
mvn exec:java@api-coverage-gate
```

Выводит обе метрики и методы без вызовов. Порог для одного запуска можно задать параметром, например `-Dapi.coverage.min.operations=95`.

## Проверка кода

Checkstyle проверяет код фреймворка и тестов по правилам `checkstyle.xml`: импорты без `*` и без лишних, имена классов, методов и переменных, скобки у `if` и `for`, частые ошибки (`==` для строк, пустой `catch`, `equals` без `hashCode`), длина строки до 150 символов.

```bash
mvn checkstyle:check
```

Нарушения выводятся в консоль с файлом и строкой. В CI эта проверка выполняется до тестов.

## CI

Workflow [`.github/workflows/tests.yml`](.github/workflows/tests.yml) (GitHub Actions) запускается на каждый PR в release-ветку (`release/...`) или main, после слияния в них и вручную: Actions → Tests → Run workflow. Кнопка ручного запуска появляется, когда workflow есть в ветке по умолчанию — main.

1. Собирает код и проверяет его Checkstyle. Если сборка или проверка упала, тесты не запускаются.
2. Поднимает стенд и Selenoid (`docker compose up -d`), скачивает образы браузеров и ждёт готовности стенда. Без кеша стенд создаёт базу, это 10–20 минут. Готовая база сохраняется в кеш GitHub Actions до тестов (`scripts/stand-data.sh`), и следующие прогоны поднимают стенд с ней за несколько минут. Кеш создаётся заново, когда выходит новый образ backend или db или меняется `docker-compose.yml`. Если стенд с кешем не поднимается, кеш можно удалить: Actions → Caches.
3. Запускает все API- и UI-тесты в Chrome параллельно, затем E2E-03 в Firefox.
4. Строит отчёт о покрытии API и проверяет порог покрытия: если покрытие ниже порога, прогон падает (см. «Порог покрытия»).
5. Сохраняет результаты Allure и отчёт о покрытии в артефактах прогона: страница прогона → Artifacts. К результатам Allure добавляется описание окружения для блока Environment (`scripts/allure-environment.sh`).
6. Из release-веток и main (после слияния, не из PR) публикует отчёты на GitHub Pages: https://iuliia-kovalenko.github.io/open-mrs-testing-framework/
   - `allure/` — отчёт Allure последнего прогона с трендами; ветка указана в названии отчёта; хранятся 20 последних прогонов, каждый в `allure/<номер прогона>/`;
   - `coverage/` — отчёт о покрытии API последнего прогона.
7. Отправляет сообщение в Telegram: итог прогона, сборка и Checkstyle, число пройденных, упавших и пропущенных тестов, покрытие API и ссылки на прогон, отчёт Allure и отчёт о покрытии. Для PR вместо ссылок на отчёты — ссылка на артефакты прогона.

Отчёты публикуются и после упавших тестов или порога покрытия, а сам прогон остаётся красным. Значение заголовка `Authorization` в логах и в отчёте Allure скрыто.

Если тесты упали, в конце джобы `tests` печатаются логи стенда и отчёт MariaDB о последнем deadlock (шаг «Database deadlock on failure»): какие две транзакции заблокировали друг друга. Сервер в этом случае отвечает 500 `Deadlock found when trying to get lock`. Номер в строке `WE ROLL BACK TRANSACTION` у MariaDB 10.11 может не совпадать с прерванной транзакцией: какой запрос прервали, видно по тому, какой тест получил 500.

Так был найден deadlock между SQL-очисткой одного теста и сохранением показателей (`POST /encounter`) в соседнем потоке. Поэтому `DbClient` открывает соединения с уровнем изоляции READ COMMITTED: запросы тестов не блокируют промежутки индексов, куда сервер вставляет новые строки.

GitHub Pages включается один раз, после первой публикации — когда появится ветка `gh-pages` (нужны права администратора репозитория): Settings → Pages → Build and deployment → Source: Deploy from a branch, ветка `gh-pages`, папка `/ (root)`.

### Уведомление в Telegram

Сообщение отправляет скрипт `scripts/notify-telegram.sh` через Telegram Bot API от имени бота. Запускать бота на сервере не нужно: CI отправляет один HTTP-запрос с токеном бота. Настройка выполняется один раз:

1. Создать бота: в Telegram написать [@BotFather](https://t.me/BotFather) команду `/newbot`, задать имя. BotFather пришлёт токен бота.
2. Добавить бота в чат команды и отправить в чат команду `/start@<имя бота>`. Если в группе есть темы, команду нужно отправить в ту тему, куда должны приходить сообщения.
3. Узнать id чата: открыть в браузере `https://api.telegram.org/bot<токен>/getUpdates` и взять `chat.id` из последнего сообщения. У группы id отрицательный. Для группы с темами там же взять `message_thread_id` — id темы.
4. Добавить секреты репозитория (нужны права администратора): Settings → Secrets and variables → Actions → New repository secret:
   - `TELEGRAM_BOT_TOKEN` — токен бота;
   - `TELEGRAM_CHAT_ID` — id чата;
   - `TELEGRAM_THREAD_ID` — id темы, только для группы с темами. Без него сообщение уходит в общую тему (General).

Пока секретов нет, текст сообщения только печатается в логе прогона. Если Telegram не принял сообщение (неверный токен, бот не в чате), шаг отмечается ошибкой, а прогон остаётся зелёным. Отменённые прогоны (новый коммит в PR) сообщений не отправляют.

## Структура проекта

```text
open-mrs-testing-framework
├── .github/
│   ├── pages/index.html           # главная страница отчётов на GitHub Pages
│   └── workflows/tests.yml        # CI: стенд, тесты, публикация отчётов, сообщение в Telegram
├── config/
│   └── browsers.json              # браузеры Selenoid для UI-тестов
├── docs/                          # схемы для README
│   └── api/
│       └── openmrs-tested-api.yaml    # методы, которые проверяют тесты: основа отчёта о покрытии API
├── scripts/
│   ├── allure-environment.sh      # окружение прогона для блока Environment в отчёте Allure
│   ├── notify-telegram.sh         # сообщение об итогах прогона CI в Telegram
│   ├── pull-browser-images.sh     # скачать образ браузера для Selenoid
│   ├── stand-data.sh              # сохранить и восстановить базу стенда (кеш CI)
│   └── wait-for-stand.sh          # ожидание готовности стенда
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── api/               # всё для работы с REST API
│   │   │   │   ├── configs/       # Config: config.properties и параметры -D
│   │   │   │   ├── db/            # SQL-проверки через JDBC: DbClient, DbQueries, DbSteps
│   │   │   │   │   └── rows/      # модели строк таблиц
│   │   │   │   ├── generators/    # случайные данные и даты
│   │   │   │   ├── models/        # модели запросов и ответов, enum значений
│   │   │   │   │   └── comparison/  # сравнение запроса с ответом
│   │   │   │   ├── requests/
│   │   │   │   │   ├── skeleton/  # Endpoint, интерфейсы, Requester-ы
│   │   │   │   │   └── steps/     # Steps: данные, предусловия, чтение
│   │   │   │   └── specs/         # RequestSpecs, ResponseSpecs
│   │   │   ├── common/            # общее для API- и UI-тестов
│   │   │   │   ├── annotations/   # @WithPatient, @WithActiveVisit, @WithAppointment, @WithUser, @AdminSession, @Browsers, @WithProxy
│   │   │   │   ├── assertions/    # AppointmentAssert, ObservationsAssert: проверки данных из API
│   │   │   │   ├── extensions/    # готовят данные, вход в UI, прокси и пропуск по браузеру
│   │   │   │   ├── reporting/     # шаги Allure, порог покрытия API (ApiCoverageGate)
│   │   │   │   └── storage/       # созданные пациенты и учётные записи для очистки
│   │   │   └── ui/
│   │   │       ├── elements/      # BaseElement и элементы страниц
│   │   │       ├── mocks/         # NetworkMocks: подмена ответов сервера через прокси Selenide
│   │   │       └── pages/         # BasePage и Page Object
│   │   └── resources/
│   │       ├── config.properties
│   │       └── model-comparison.properties
│   └── test/
│       ├── java/
│       │   ├── api/               # тесты: auth, patient, appointment, visit, e2e
│       │   ├── base/              # BaseTest: softly и очистка данных
│       │   └── ui/                # BaseUiTest: Selenide и Selenoid; UI-тесты
│       └── resources/
│           └── junit-platform.properties  # параллельный запуск тестов
├── checkstyle.xml                 # правила Checkstyle
├── docker-compose.yml             # стенд OpenMRS, Selenoid и сервис tests
├── swagger-coverage-config.json   # настройки отчёта о покрытии API
├── swagger-coverage-logback.xml   # логи утилиты отчёта: только предупреждения и ошибки
├── pom.xml
└── README.md
```
