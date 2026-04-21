# Photogram (микросервисный проект)

Многомодульный проект на Spring Boot для задания Photogram.

## Модули

- `users` — сервис пользователей (реализован).
- `comments` — сервис комментариев.
- `images` — сервис изображений.
- `gateway` — API-шлюз.
- `frontend` — SSR веб-интерфейс, работающий через `gateway`.

## API сервиса users

Базовый URL: `http://localhost:8081`

1. `POST /registration`  
   Тело: `{"username":"string","password":"string"}`
2. `POST /authorization`  
   Тело: `{"username":"string","password":"string"}`
3. `GET /authorization`  
   Проверка токена/cookie.
4. `POST /users/{user_id}/collections`  
   Тело: `{"image_id":"string"}`
5. `DELETE /users/{user_id}/collections`  
   Тело: `{"image_id":"string"}`
6. `GET /users/{user_id}/collections`
7. `GET /users?limit={int}&skip={int}`

Swagger UI:
- `http://localhost:8081/swagger-ui/index.html`

## API сервиса comments

Базовый URL: `http://localhost:8082`

1. `POST /images/{image_id}/comments`  
   Тело: `{"comment_text":"string","user_id":"uuid"}`
2. `GET /images/{image_id}/comments`
3. `GET /images/{image_id}/comments/{comment_id}`
4. `DELETE /images/{image_id}/comments/{comment_id}`

Swagger UI:
- `http://localhost:8082/swagger-ui/index.html`

## API сервиса images

Базовый URL: `http://localhost:8083`

1. `POST /images`  
   Тело: `{"image_base64":"string","user_id":"uuid"}`
2. `GET /images/{image_id}`
3. `DELETE /images/{image_id}`

Swagger UI:
- `http://localhost:8083/swagger-ui/index.html`

## API сервиса gateway

Базовый URL: `http://localhost:8080`

1. `POST /registration`  
   Тело: `{"username":"string","password":"string"}`
2. `POST /authorization`  
   Тело: `{"username":"string","password":"string"}`
3. `POST /users/me/collections`  
   Тело: `{"image_base64":"string"}`  
   Метод требует авторизации, `user_id` берётся из cookie/токена.
4. `DELETE /users/me/collections`  
   Тело: `{"image_id":"string"}`  
   Метод требует авторизации, `user_id` берётся из cookie/токена.
5. `GET /users/{user_id}/collections`
6. `GET /users?limit={int}&skip={int}`
7. `GET /images/{image_id}`
8. `POST /images/{image_id}/comments`  
   Тело: `{"comment_text":"string"}`  
   Метод требует авторизации, `user_id` берётся из cookie/токена.
9. `GET /images/{image_id}/comments`
10. `DELETE /images/{image_id}/comments/{comment_id}`  
    Метод требует авторизации, удалять можно только свой комментарий.

Особенности авторизации gateway:
- gateway проксирует auth-cookie из `users`;
- при `POST /authorization` gateway дополнительно выставляет httpOnly cookie с `user_id`;
- для защищённых `/users/me/...` и операций комментариев user-id резолвится из этой cookie или по токену.

Swagger UI:
- `http://localhost:8080/swagger-ui/index.html`

## SSR frontend

Базовый URL: `http://localhost:8090`

Основные страницы:
- `GET /` — главная страница (авторизация/регистрация + preview пользователей).
- `GET /users` — список пользователей.
- `GET /users/{userId}/collection` — коллекция выбранного пользователя.
- `GET /images/{imageId}` — изображение и комментарии.

Действия из веб-форм:
- `POST /auth/login`
- `POST /auth/register`
- `POST /auth/logout`
- `POST /me/images` (multipart upload: `imageFile`)
- `POST /me/images/delete`
- `POST /images/{imageId}/comments`
- `POST /images/{imageId}/comments/{commentId}/delete`

Фронтенд не ходит напрямую в `users/comments/images`, все операции выполняются через `gateway`.
Для загрузки изображения frontend принимает файл (`multipart/form-data`), преобразует его в base64
на своей стороне и отправляет в gateway в формате `{"image_base64":"..."}`.

## Бизнес-логика comments

Сервис комментариев реализует:
- добавление комментария к изображению;
- получение всех комментариев изображения (только неудалённые);
- получение конкретного комментария изображения (только неудалённый);
- удаление комментария по принципу `soft delete` (проставляется флаг удаления).

Сущность `Comment` хранит:
- `comment_id`;
- `image_id`;
- `user_id`;
- `comment_text`;
- `is_deleted`;
- `created_at`.

## Бизнес-логика images

Сервис изображений реализует:
- добавление нового изображения в формате base64;
- получение изображения по `image_id` (только неудалённого);
- удаление изображения по принципу `soft delete` (проставляется флаг удаления).

Сущность `Image` хранит:
- `image_id`;
- `user_id`;
- `image_base64`;
- `is_deleted`.

## Устойчивость к отказам (Part 5)

### Healthcheck endpoints

Во всех модулях реализован endpoint:
- `GET /healthcheck` -> `200 OK`, если модуль запущен.

### Rollback в gateway

Реализована полная компенсация для операций, затрагивающих `users` и `images`:

- `POST /users/me/collections`:
  1) gateway создаёт изображение в `images`;
  2) добавляет `image_id` в коллекцию в `users`;
  3) если шаг 2 падает, gateway удаляет созданное изображение в `images`.

- `DELETE /users/me/collections`:
  1) gateway удаляет `image_id` из коллекции в `users`;
  2) удаляет изображение в `images`;
  3) если шаг 2 падает, gateway добавляет `image_id` обратно в коллекцию в `users`.

### Retry + Circuit Breaker для всех GET в gateway

Для всех чтений через gateway (`GET /users`, `GET /users/{id}/collections`,
`GET /images/{id}`, `GET /images/{id}/comments`) используется in-memory resilience-слой:

- **Retry**:
  - повтор запроса до `max-attempts` для временных ошибок (`5xx`, `ResourceAccessException`);
  - задержка между попытками `delay-ms`.

- **Circuit Breaker**:
  - после `failure-threshold` неуспешных read-операций открывается circuit (`OPEN`);
  - в `OPEN` gateway сразу возвращает `503`, без downstream-вызова;
  - после `open-timeout-ms` выполняется проба восстановления:
    - сначала вызывается downstream `GET /healthcheck`;
    - при успехе circuit переходит в `HALF_OPEN`, пропускается реальный `GET`;
    - если реальный `GET` успешен -> `CLOSED`, иначе снова `OPEN`.

В логах gateway пишутся переходы состояний circuit breaker:
- `CLOSED -> OPEN`
- `OPEN -> HALF_OPEN`
- `HALF_OPEN -> CLOSED` (или обратно в `OPEN` при неудаче).

### Альтернатива `Thread.sleep` в retry

В текущей реализации задержка между retry-итерациями сделана через `Thread.sleep`.
Для учебного проекта это нормально и прозрачно.

Альтернативный вариант для дальнейшего развития: `ScheduledExecutorService` +
`CompletableFuture.delayedExecutor(...)`.

Суть подхода:
- вместо прямого `sleep` создаётся отложенная задача на scheduler;
- задача по таймеру завершает `CompletableFuture`;
- код продолжает выполнение после завершения future.

Зачем так делать:
- архитектурно это более управляемый вариант, чем прямой `sleep`;
- проще эволюционировать в сторону неблокирующей/асинхронной модели;
- удобнее централизованно управлять механизмом задержек и тестированием.

Важно: в текущем синхронном MVC-потоке и `sleep`, и `future.join()` всё равно удерживают
пользовательский запрос до завершения retry-паузы. Полностью неблокирующий подход потребует
асинхронного контракта (например, `CompletableFuture` без `join` или reactive-пайплайн).

Пример, как заменить `Thread.sleep` на scheduler-паузу:

```java
private final ScheduledExecutorService scheduler =
    Executors.newSingleThreadScheduledExecutor();

private void waitDelay() {
  if (retryDelayMs <= 0L) {
    return;
  }

  Executor delayed = CompletableFuture.delayedExecutor(
      retryDelayMs, TimeUnit.MILLISECONDS, scheduler
  );

  CompletableFuture<Void> pause = new CompletableFuture<>();
  delayed.execute(() -> pause.complete(null));
  pause.join(); // в sync MVC это всё еще блокирует request thread
}
```

### Автоматический demo-скрипт

Скрипт:
- `scripts/gateway-resilience-check.sh`

Что делает скрипт:
- поднимает `users/comments/images/gateway` через `gradle :module:bootRun` c профилем `local`;
- использует file-based H2 только в режиме скрипта (`DB_CLOSE_ON_EXIT=FALSE`);
- проверяет `healthcheck`;
- прогоняет сценарии baseline, retry+circuit breaker, rollback;
- печатает для каждого шага HTTP-статус и время ответа;
- печатает итог `Passed/Failed`.

Поведение cleanup:
- по умолчанию временные H2-файлы скрипта удаляются;
- логи остаются в `build/resilience-check-logs`;
- чтобы сохранить временные артефакты:
  - `PRESERVE_ARTIFACTS=true ./scripts/gateway-resilience-check.sh`

## Конфигурация и профили

Файлы конфигурации users:
- `users/src/main/resources/application.yaml` — базовый конфиг.
- `users/src/main/resources/application-local.yaml` — профиль `local` (H2, Liquibase выключен).
- `users/src/main/resources/application-prod.yaml` — профиль `prod` (PostgreSQL, Liquibase + `ddl-auto=validate`).

Файлы конфигурации comments:
- `comments/src/main/resources/application.yaml` — базовый конфиг.
- `comments/src/main/resources/application-local.yaml` — профиль `local` (H2, Liquibase выключен).
- `comments/src/main/resources/application-prod.yaml` — профиль `prod` (PostgreSQL, Liquibase + `ddl-auto=validate`).

Файлы конфигурации images:
- `images/src/main/resources/application.yaml` — базовый конфиг.
- `images/src/main/resources/application-local.yaml` — профиль `local` (H2, Liquibase выключен).
- `images/src/main/resources/application-prod.yaml` — профиль `prod` (PostgreSQL, Liquibase + `ddl-auto=validate`).

Файлы конфигурации gateway:
- `gateway/src/main/resources/application.yaml` — базовый конфиг.
- `gateway/src/main/resources/application-local.yaml` — профиль `local`.
- `gateway/src/main/resources/application-prod.yaml` — профиль `prod`.

Файлы конфигурации frontend:
- `frontend/src/main/resources/application.yaml` — базовый конфиг.
- `frontend/src/main/resources/application-local.yaml` — профиль `local`.
- `frontend/src/main/resources/application-prod.yaml` — профиль `prod`.

Вынесенные параметры users:
- `users.server.port`
- `users.auth.cookie-name`
- `users.datasource.username`
- `users.datasource.password`
- `users.datasource.url` (prod)

Вынесенные параметры comments:
- `comments.server.port`
- `comments.datasource.username`
- `comments.datasource.password`
- `comments.datasource.url` (prod)

Вынесенные параметры images:
- `images.server.port`
- `images.datasource.username`
- `images.datasource.password`
- `images.datasource.url` (prod)

Вынесенные параметры gateway:
- `gateway.server.port`
- `gateway.user-id-cookie-name`
- `users.service.url`
- `comments.service.url`
- `images.service.url`
- `gateway.retry.max-attempts`
- `gateway.retry.delay-ms`
- `gateway.cb.failure-threshold`
- `gateway.cb.open-timeout-ms`

Вынесенные параметры frontend:
- `frontend.server.port`
- `frontend.gateway.url`
- `frontend.auth.cookie-name`
- `frontend.auth.user-id-cookie-name`
- `frontend.upload.max-file-size-bytes`

Внешние env-файлы профилей:
- `env/local.env`
- `env/prod.env`
- примеры для коммита:
  - `env/local.env.example`
  - `env/prod.env.example`

По умолчанию активен профиль `prod`.
Для локального запуска в IDEA/CLI указывайте `--spring.profiles.active=local`.

## Запуск

Локальный запуск users:

```bash
./gradlew :users:bootRun --args='--spring.profiles.active=local'
```

Локальный запуск comments:

```bash
./gradlew :comments:bootRun --args='--spring.profiles.active=local'
```

Локальный запуск images:

```bash
./gradlew :images:bootRun --args='--spring.profiles.active=local'
```

Локальный запуск gateway:

```bash
./gradlew :gateway:bootRun --args='--spring.profiles.active=local'
```

Локальный запуск frontend:

```bash
./gradlew :frontend:bootRun --args='--spring.profiles.active=local'
```

SSR UI в локальном профиле:
- `http://localhost:8090/`

Сборка jar users (имя фиксировано: `app.jar`):

```bash
./gradlew :users:bootJar
```

Сборка jar comments (имя фиксировано: `app.jar`):

```bash
./gradlew :comments:bootJar
```

Сборка jar images (имя фиксировано: `app.jar`):

```bash
./gradlew :images:bootJar
```

Сборка jar gateway (имя фиксировано: `app.jar`):

```bash
./gradlew :gateway:bootJar
```

## Docker (users)

Dockerfile расположен в `users/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :users:bootJar
docker build -f users/Dockerfile -t photogram-users ./users
```

## Docker (comments)

Dockerfile расположен в `comments/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :comments:bootJar
docker build -f comments/Dockerfile -t photogram-comments ./comments
```

## Docker (images)

Dockerfile расположен в `images/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :images:bootJar
docker build -f images/Dockerfile -t photogram-images ./images
```

## Docker (gateway)

Dockerfile расположен в `gateway/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :gateway:bootJar
docker build -f gateway/Dockerfile -t photogram-gateway ./gateway
```

## Docker (frontend)

Dockerfile расположен в `frontend/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :frontend:bootJar
docker build -f frontend/Dockerfile -t photogram-frontend ./frontend
```

## Docker Compose (Part 7)

Файлы orchestration:
- `docker-compose.yml`
- `deploy/nginx/nginx.conf`
- `deploy/postgres/init/01-create-photogram-databases.sh`

Что поднимается:
- `users`, `comments`, `images`, `gateway`
- единый контейнер `postgres` с отдельными БД: `users_db`, `comments_db`, `images_db`
- `nginx` (единственная внешняя точка входа)

Важно:
- наружу опубликован только `nginx` (`http://localhost`);
- `nginx` проксирует только в `gateway`;
- схема БД создаётся Liquibase при старте сервисов в профиле `prod`;
- Hibernate в `prod` работает в режиме `validate`.
- все параметры берутся из `env/prod.env` (единый источник для compose и spring-конфигурации).

Запуск:

```bash
./gradlew :users:bootJar :comments:bootJar :images:bootJar :gateway:bootJar
docker compose up --build
```

Остановка:

```bash
docker compose down
```

## Тесты и качество кода

### Что запускается командой `check`

Для каждого модуля:
- unit/integration тесты (`test`);
- форматирование (`spotlessCheck`);
- статический анализ (`checkstyle`, `pmd`);
- проверка покрытия JaCoCo.

### Покрытие тестами

Глобально настроено правило:
- минимум `80%` покрытия строк (`LINE COVEREDRATIO >= 0.80`) на модуль.

Из проверки покрытия исключены:
- `**/dto/**`
- `**/entity/**`
- `**/*Application.class`

### Настройки quality-инструментов

- `google-java-format` через Spotless.
- `Checkstyle` (google checks, warnings запрещены).
- `PMD` (`bestpractices` + `errorprone`).
- Все правила применяются централизованно в корневом `build.gradle.kts`.

## Полезные команды

Проверка всего проекта:

```bash
./gradlew check
```

Проверка только users:

```bash
./gradlew :users:check
```

Проверка только comments:

```bash
./gradlew :comments:check
```

Проверка только images:

```bash
./gradlew :images:check
```

Проверка только gateway:

```bash
./gradlew :gateway:check
```

Проверка только frontend:

```bash
./gradlew :frontend:check
```

Отчёт покрытия users:

```bash
./gradlew :users:jacocoTestReport
```

Отчёт покрытия gateway:

```bash
./gradlew :gateway:jacocoTestReport
```

Отчёт покрытия comments:

```bash
./gradlew :comments:jacocoTestReport
```

Отчёт покрытия images:

```bash
./gradlew :images:jacocoTestReport
```

## Ручная проверка API

Готовые HTTP-запросы для users:
- `rest/users-api.rest`

Готовые HTTP-запросы для comments:
- `rest/comments-api.rest`

Готовые HTTP-запросы для images:
- `rest/images-api.rest`

Готовые HTTP-запросы для gateway:
- `rest/gateway-api.rest`

Сценарий resilience/rollback для gateway:
- `rest/gateway-resilience-demo.rest`
