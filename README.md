# Pet Hotel

Система бронирования вольеров для сотрудников гостиницы. Backend использует Spring Boot, PostgreSQL, Flyway и JWT. Интерфейс работает на React.

## Запуск

Нужны Docker и Docker Compose. Для сборки вне Docker нужны JDK 21 и Maven 3.9.

1. Скопируйте `.env.example` в корневой `.env`. Заполните `POSTGRES_PASSWORD`, `JWT_SECRET_BASE64` и `BOOTSTRAP_ADMIN_PASSWORD`. Временный пароль администратора должен содержать минимум 12 символов, включая строчные и заглавные буквы, цифру и специальный символ.
2. Сгенерируйте ключ JWT командой `openssl rand -base64 32`. В PowerShell 7 можно выполнить `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`.
3. Из корня репозитория запустите `docker compose up -d --build --wait`. Эта команда поднимет PostgreSQL, backend и React через Nginx. Flyway применит миграции при старте backend.
4. Откройте [интерфейс](http://localhost:3000). Команда `docker compose ps` показывает состояние трёх сервисов. Для API доступны [health](http://localhost:8080/actuator/health), [Swagger UI](http://localhost:8080/swagger-ui.html) и [OpenAPI JSON](http://localhost:8080/v3/api-docs).

Порты на хосте по умолчанию: frontend `3000`, backend `8080`, PostgreSQL `5437`. Все опубликованы на `127.0.0.1`. Обычная команда `docker compose down` останавливает сервисы, а данные PostgreSQL остаются в именованном томе.

Учётная запись `BOOTSTRAP_ADMIN_USERNAME` создаётся при первом запуске с пустой таблицей пользователей. После первого входа смените временный пароль и войдите повторно. Swagger UI и схема открываются локально, а операции API проверяют JWT и роли. Для frontend задайте его origin в `CORS_ALLOWED_ORIGINS`, если он отличается от стандартных локальных origin.

## Откуда берутся переменные окружения

- При запуске из корня Compose читает `.env` рядом с `docker-compose.yaml`. Флаг `--env-file` позволяет выбрать другой файл. Переменные текущей оболочки имеют приоритет.
- Compose передаёт PostgreSQL и backend только значения, перечисленные в `environment` соответствующего сервиса. Spring читает их из окружения процесса через `application.properties`. При запуске Spring напрямую из IntelliJ укажите `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET_BASE64` и `BOOTSTRAP_ADMIN_PASSWORD` в конфигурации запуска.
- React обращается к относительным URL `/api/…`, а Nginx отправляет запросы в `backend:8080` внутри Compose. JWT-ключ и пароль БД идут в окружение backend. Для отдельного запуска Vite параметр `BACKEND_PORT` берётся из корневого `.env` и используется только для локального прокси.

## Тесты backend

Запустите PostgreSQL через Compose и создайте отдельную базу для тестов, например `docker compose exec postgres createdb -U postgres pet_hotel_test`. При другом `POSTGRES_USER` подставьте его в команду. Задайте `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`. По умолчанию тестовый профиль использует `jdbc:postgresql://localhost:5437/pet_hotel_test`. Затем выполните `mvn -pl backend -am test`. Тесты готовят данные в тестовой базе, поэтому указывайте только выделенную базу.

[Контракты API КР №3](docs/kr3-api.md)
