# Photogram (микросервисный проект)

Многомодульный проект на Spring Boot для задания Photogram.

## Скриншоты интерфейса

Ниже показан основной пользовательский сценарий: регистрация/вход, переход к коллекции, загрузка изображения, просмотр карточки изображения с комментариями и список пользователей.

1. Главная страница с формой входа и регистрации.

![Главная страница: вход и регистрация](deploy/pics/pic1.png)

2. Успешная регистрация пользователя и переход к авторизации.

![Сообщение об успешной регистрации](deploy/pics/pic2.png)

3. Домашняя страница после входа: быстрый переход к списку пользователей и своей коллекции.

![Главная после входа](deploy/pics/pic3.png)

4. Страница коллекции до загрузки изображений: форма загрузки и информация о коллекции.

![Коллекция без изображений](deploy/pics/pic4.png)

5. Коллекция после загрузки изображения: отображается добавленное фото.

![Коллекция после загрузки изображения](deploy/pics/pic5.png)

6. Страница изображения: полноразмерный просмотр, блок комментариев и пример добавленного комментария.

![Страница изображения и комментарии](deploy/pics/pic6.png)

7. Страница пользователей: пагинация (limit/skip) и карточки доступных пользователей.

![Список пользователей](deploy/pics/pic7.png)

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
   Проверка токена/cookie. Возвращает `200`, если сессия активна, и `401` иначе.
4. `GET /authorization/me`
   Возвращает текущего пользователя по токену/cookie: `{"userId":"uuid","token":"string"}`.
   Используется gateway для trusted `user_id` в защищённых операциях.
5. `POST /users/{user_id}/collections`
   Тело: `{"image_id":"string"}`
6. `DELETE /users/{user_id}/collections`
   Тело: `{"image_id":"string"}`
7. `GET /users/{user_id}/collections`
8. `GET /users?limit={int}&skip={int}`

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
   Метод требует авторизации, `user_id` берётся из `users GET /authorization/me`.
4. `DELETE /users/me/collections`
   Тело: `{"image_id":"string"}`
   Метод требует авторизации, `user_id` берётся из `users GET /authorization/me`.
5. `GET /users/{user_id}/collections`
6. `GET /users?limit={int}&skip={int}`
7. `GET /images/{image_id}`
8. `POST /images/{image_id}/comments`
   Тело: `{"comment_text":"string"}`
   Метод требует авторизации, `user_id` берётся из `users GET /authorization/me`.
9. `GET /images/{image_id}/comments`
10. `DELETE /images/{image_id}/comments/{comment_id}`
    Метод требует авторизации, удалять можно только свой комментарий.

Особенности авторизации gateway:
- gateway проксирует auth-cookie из `users`;
- при `POST /authorization` gateway дополнительно выставляет httpOnly cookie с `user_id` для SSR/UI;
- для защищённых `/users/me/...` и операций комментариев gateway получает trusted `user_id`
  через `users GET /authorization/me`;
- `user-id` cookie не используется как источник прав доступа.

Swagger UI:
- `http://localhost:8080/swagger-ui/index.html`

## Роль gateway

Gateway — единая API-точка входа и слой orchestration. Он не хранит собственные
бизнес-сущности в БД, а принимает внешний запрос, определяет текущего пользователя,
вызывает нужные микросервисы и отвечает за операции, которые затрагивают несколько
сервисов одновременно.

Что делает gateway:
- скрывает внутренние адреса `users`, `images`, `comments` от клиента;
- проксирует простые операции регистрации, авторизации и чтения;
- определяет `me` для защищённых endpoints через `users GET /authorization/me`;
- создаёт изображение и добавляет его в коллекцию одной внешней операцией
  `POST /users/me/collections`;
- удаляет изображение из коллекции и из `images` одной внешней операцией
  `DELETE /users/me/collections`;
- выполняет компенсационный rollback, если одна часть операции users+images уже прошла,
  а следующая часть упала;
- перед созданием комментария проверяет, что изображение существует;
- перед удалением комментария проверяет, что текущий пользователь является автором;
- применяет Retry и Circuit Breaker для GET-операций чтения.

Почему user-id получается через `users GET /authorization/me`:
- `users` хранит сессии и является источником истины для связи `token -> userId`;
- `auth-token` можно передавать как cookie или как `Authorization: Bearer`, но это один и тот же
  токен;
- `user-id` cookie остаётся только подсказкой для SSR/UI и не используется для прав доступа;
- gateway не хранит локальную token->userId мапу, поэтому restart gateway не ломает
  авторизационный контекст.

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

### Справочник properties

Параметры `users`:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `users.server.port` | `8081` | `users` | Порт HTTP-сервера users-service. В Docker/локальном запуске нужен, чтобы gateway и healthcheck знали, где доступен сервис. |
| `users.auth.cookie-name` | `auth-token` | `users`, `gateway`, `frontend` | Имя cookie с auth-token. Users выставляет эту cookie при логине, gateway и frontend прокидывают её дальше. |
| `users.datasource.url` | `jdbc:postgresql://localhost:5432/users_db` в `prod` | `users` | JDBC URL БД пользователей. В `local` используется H2 in-memory, в `prod` PostgreSQL. |
| `users.datasource.username` | `sa` в `local`, `users` в `prod` | `users` | Логин подключения к БД users. |
| `users.datasource.password` | пустой в `local`, `users` в `prod` | `users` | Пароль подключения к БД users. |

Параметры `comments`:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `comments.server.port` | `8082` | `comments` | Порт HTTP-сервера comments-service. |
| `comments.datasource.url` | `jdbc:postgresql://localhost:5432/comments_db` в `prod` | `comments` | JDBC URL БД комментариев. В `local` используется H2 in-memory, в `prod` PostgreSQL. |
| `comments.datasource.username` | `sa` в `local`, `comments` в `prod` | `comments` | Логин подключения к БД comments. |
| `comments.datasource.password` | пустой в `local`, `comments` в `prod` | `comments` | Пароль подключения к БД comments. |

Параметры `images`:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `images.server.port` | `8083` | `images` | Порт HTTP-сервера images-service. |
| `images.datasource.url` | `jdbc:postgresql://localhost:5432/images_db` в `prod` | `images` | JDBC URL БД изображений. В `local` используется H2 in-memory, в `prod` PostgreSQL. |
| `images.datasource.username` | `sa` в `local`, `images` в `prod` | `images` | Логин подключения к БД images. |
| `images.datasource.password` | пустой в `local`, `images` в `prod` | `images` | Пароль подключения к БД images. |

Параметры `gateway`:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `gateway.server.port` | `8080` | `gateway` | Порт HTTP-сервера gateway. Это основной API endpoint для frontend и ручного API-тестирования. |
| `gateway.user-id-cookie-name` | `user-id` | `gateway` | Имя cookie с userId для SSR/UI. Gateway выставляет её после логина, но не использует как источник прав доступа. |
| `users.service.url` | `http://localhost:8081` | `gateway` | Base URL users-service. Gateway вызывает по нему регистрацию, авторизацию, `/authorization/me`, коллекции и список пользователей. |
| `comments.service.url` | `http://localhost:8082` | `gateway` | Base URL comments-service. Gateway вызывает по нему создание, чтение и удаление комментариев. |
| `images.service.url` | `http://localhost:8083` | `gateway` | Base URL images-service. Gateway вызывает по нему создание, чтение и soft-delete изображений. |
| `gateway.retry.max-attempts` | `3` | `gateway` | Максимальное количество попыток для retry GET-операций чтения при временных ошибках downstream-сервиса. |
| `gateway.retry.delay-ms` | `150` | `gateway` | Пауза между retry-попытками в миллисекундах. |
| `gateway.cb.failure-threshold` | `3` | `gateway` | Сколько подряд неуспешных read-операций нужно накопить, чтобы открыть Circuit Breaker. |
| `gateway.cb.open-timeout-ms` | `5000` | `gateway` | Сколько миллисекунд circuit остаётся `OPEN` перед healthcheck-пробой восстановления. |

Параметры `frontend`:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `frontend.server.port` | `8090` | `frontend` | Порт SSR frontend. В Docker Nginx проксирует внешний трафик во frontend. |
| `frontend.gateway.url` | `http://localhost:8080` | `frontend` | Base URL gateway. Frontend не ходит напрямую в `users/comments/images`, все API-вызовы идут через gateway. |
| `frontend.auth.cookie-name` | `auth-token` | `frontend` | Имя auth cookie. Frontend проверяет её наличие для UI-состояния и прокидывает в gateway. |
| `frontend.auth.user-id-cookie-name` | `user-id` | `frontend` | Имя cookie с userId для UI. Используется, чтобы понять, открыта ли коллекция текущего пользователя. |
| `frontend.auth.username-cookie-name` | `username` | `frontend` | Имя cookie с username для отображения имени пользователя в SSR-шапке. |
| `frontend.upload.max-file-size-bytes` | `5242880` | `frontend` | Максимальный размер исходного файла изображения в байтах, который frontend примет и преобразует в base64 перед отправкой в gateway. |
| `frontend.user-lookup.limit` | `1000` | `frontend` | Лимит выборки пользователей для UI lookup, например для отображения имён авторов комментариев. |

Пояснение по размеру изображения:
- `5242880` — это байты, то есть `5 * 1024 * 1024` = 5 MiB;
- лимит применяется к исходному multipart-файлу до преобразования в base64;
- base64 увеличивает объём примерно на 33%, поэтому файл 5 MiB превращается примерно в 6.7 MiB
  строковых данных плюс JSON overhead;
- Spring multipart-лимиты в `prod` выставлены в `20MB`, чтобы HTTP upload не отвалился раньше
  прикладной проверки и чтобы оставался запас под multipart overhead;
- 5 MiB выбран как учебный компромисс: достаточно для демонстрационных изображений, но не даёт
  легко перегрузить память и БД, потому что изображение хранится прямо как base64-строка.

Параметры PostgreSQL Docker init:

| Property | Default | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `POSTGRES_USER` | `postgres` | контейнер `postgres` | Суперпользователь PostgreSQL при старте контейнера. |
| `POSTGRES_PASSWORD` | `postgres` | контейнер `postgres` | Пароль суперпользователя PostgreSQL. |
| `POSTGRES_DB` | `postgres` | контейнер `postgres` | База по умолчанию, с которой стартует PostgreSQL container. |
| `USERS_DB_NAME` | `users_db` | init-скрипт PostgreSQL | Имя отдельной БД для users-service. |
| `USERS_DB_USER` | `users` | init-скрипт PostgreSQL | Пользователь-владелец БД users. |
| `USERS_DB_PASSWORD` | `users` | init-скрипт PostgreSQL | Пароль пользователя БД users. |
| `COMMENTS_DB_NAME` | `comments_db` | init-скрипт PostgreSQL | Имя отдельной БД для comments-service. |
| `COMMENTS_DB_USER` | `comments` | init-скрипт PostgreSQL | Пользователь-владелец БД comments. |
| `COMMENTS_DB_PASSWORD` | `comments` | init-скрипт PostgreSQL | Пароль пользователя БД comments. |
| `IMAGES_DB_NAME` | `images_db` | init-скрипт PostgreSQL | Имя отдельной БД для images-service. |
| `IMAGES_DB_USER` | `images` | init-скрипт PostgreSQL | Пользователь-владелец БД images. |
| `IMAGES_DB_PASSWORD` | `images` | init-скрипт PostgreSQL | Пароль пользователя БД images. |

Spring-параметры, заданные прямо в `application*.yaml`:

| Property | Значение | Где используется | Зачем нужен |
| --- | --- | --- | --- |
| `spring.profiles.default` | `prod` | все модули | По умолчанию приложение стартует в production-профиле, если явно не указать `local`. |
| `spring.jpa.open-in-view` | `false` | `users/comments/images` | Отключает Open Session in View, чтобы JPA-сессия не тянулась в web layer. |
| `spring.jpa.hibernate.ddl-auto` | `update` в `local`, `validate` в `prod` | `users/comments/images` | В `local` Hibernate может обновить H2-схему сам, в `prod` только проверяет схему, созданную Liquibase. |
| `spring.liquibase.enabled` | `false` в `local`, `true` в `prod` | `users/comments/images` | Включает миграции Liquibase для PostgreSQL и выключает их для H2 local-профиля. |
| `spring.h2.console.enabled` | `true` в `local` | `users/comments/images` | Включает H2 console для локальной отладки in-memory БД. |
| `spring.thymeleaf.cache` | `false` в `local`, `true` в `prod` | `frontend` | В local шаблоны удобно обновлять без кеша, в prod кеш ускоряет SSR rendering. |
| `spring.servlet.multipart.max-file-size` | `20MB` в `prod` | `frontend` | Верхний лимит размера одного multipart-файла на уровне Spring. |
| `spring.servlet.multipart.max-request-size` | `20MB` в `prod` | `frontend` | Верхний лимит всего multipart-запроса на уровне Spring. |
| `spring.config.import` | `optional:file:.../env/*.env[.properties]` | все модули | Позволяет подхватывать `env/local.env` или `env/prod.env` из разных рабочих директорий: IDE, CLI, Docker. |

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
- `users`, `comments`, `images`, `gateway`, `frontend`
- единый контейнер `postgres` с отдельными БД: `users_db`, `comments_db`, `images_db`
- `nginx` (единственная внешняя точка входа)

Важно:
- наружу опубликован только `nginx` (`http://localhost`);
- в SSR-варианте `nginx` проксирует во `frontend`, а `frontend` обращается только к `gateway`;
- схема БД создаётся Liquibase при старте сервисов в профиле `prod`;
- Hibernate в `prod` работает в режиме `validate`.
- все параметры берутся из `env/prod.env` (единый источник для compose и spring-конфигурации).

### Nginx

Конфиг расположен в `deploy/nginx/nginx.conf`.

Что делает Nginx:
- слушает внешний порт `80`;
- является единственным опубликованным наружу контейнером в `docker-compose.yml`;
- проксирует все запросы `/` во `frontend:8090`;
- не ходит напрямую в `users`, `comments`, `images`;
- в SSR-сценарии цепочка выглядит так: `browser -> nginx -> frontend -> gateway -> services`.

Параметры `nginx.conf`:

| Директива | Значение | Зачем нужна |
| --- | --- | --- |
| `events {}` | пустой блок | Обязательный верхнеуровневый блок Nginx. Для учебного compose не требуются отдельные worker-настройки. |
| `http { ... }` | основной HTTP-контекст | Внутри задаются лимиты, upstream и server block. |
| `client_max_body_size` | `20m` | Максимальный размер тела входящего HTTP-запроса. Нужен для upload-форм; значение согласовано со Spring multipart `20MB` и оставляет запас над прикладным лимитом 5 MiB. |
| `upstream frontend_upstream` | `frontend:8090` | Именованный backend. В Docker Compose имя `frontend` резолвится через внутреннюю docker-сеть. |
| `listen` | `80` | Порт, который слушает Nginx внутри контейнера и который опубликован как `localhost:80`. |
| `server_name` | `_` | Catch-all server name: принимает запросы с любым Host. Удобно для локального запуска. |
| `location /` | все пути | Все внешние URL проксируются во frontend, потому что первым слоем приложения является SSR UI. |
| `proxy_pass` | `http://frontend_upstream` | Передаёт запрос во frontend. Frontend уже обращается к gateway через `frontend.gateway.url`. |
| `proxy_http_version` | `1.1` | Используется современная версия HTTP для proxy-соединения; корректно работает с keep-alive и стандартными заголовками. |
| `proxy_set_header Host` | `$host` | Передаёт исходный Host во frontend. |
| `proxy_set_header X-Real-IP` | `$remote_addr` | Передаёт реальный IP клиента downstream-приложению. |
| `proxy_set_header X-Forwarded-For` | `$proxy_add_x_forwarded_for` | Добавляет IP клиента в цепочку proxy-адресов. |
| `proxy_set_header X-Forwarded-Proto` | `$scheme` | Передаёт исходную схему (`http`/`https`). Полезно, если приложение будет строить абсолютные URL. |
| `proxy_connect_timeout` | `60s` | Сколько ждать установки соединения с frontend. |
| `proxy_send_timeout` | `60s` | Сколько ждать при отправке запроса во frontend. |
| `proxy_read_timeout` | `60s` | Сколько ждать ответа от frontend. Запас нужен для операций upload и gateway retry/resilience-сценариев. |

Запуск:

```bash
./gradlew :users:bootJar :comments:bootJar :images:bootJar :gateway:bootJar :frontend:bootJar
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
