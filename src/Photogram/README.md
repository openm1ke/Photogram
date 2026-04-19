# Photogram (микросервисный проект)

Многомодульный проект на Spring Boot для задания Photogram.

## Модули

- `users` — сервис пользователей (реализован).
- `comments` — сервис комментариев.
- `images` — сервис изображений.
- `gateway` — API-шлюз.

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

## Конфигурация и профили

Файлы конфигурации users:
- `users/src/main/resources/application.yaml` — базовый конфиг.
- `users/src/main/resources/application-local.yaml` — профиль `local`.
- `users/src/main/resources/application-prod.yaml` — профиль `prod`.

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

Сборка jar users (имя фиксировано: `app.jar`):

```bash
./gradlew :users:bootJar
```

## Docker (users)

Dockerfile расположен в `users/Dockerfile` и использует уже собранный jar (без сборки внутри Docker).

Пример:

```bash
./gradlew :users:bootJar
docker build -f users/Dockerfile -t photogram-users ./users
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

Отчёт покрытия users:

```bash
./gradlew :users:jacocoTestReport
```

## Ручная проверка API

Готовые HTTP-запросы для users:
- `rest/users-api.rest`
