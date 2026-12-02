# Pet Hotel

Система бронирования вольеров для сотрудников гостиницы. Backend использует Spring Boot, PostgreSQL, Flyway и JWT.

## Запуск

Нужны Docker и Docker Compose. Для сборки вне Docker нужны JDK 21 и Maven 3.9.

1. Скопируйте `.env.example` в корневой `.env`. Заполните `POSTGRES_PASSWORD`, `JWT_SECRET_BASE64` и `BOOTSTRAP_ADMIN_PASSWORD`. Временный пароль администратора должен содержать минимум 12 символов, включая строчные и заглавные буквы, цифру и специальный символ.
2. Сгенерируйте ключ JWT командой `openssl rand -base64 32`. В PowerShell 7 можно выполнить `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`.
3. Из корня репозитория запустите `docker compose up -d --build --wait`. Compose дождётся готовности PostgreSQL, а Flyway применит миграции при старте backend.
4. Проверьте `docker compose ps` и откройте [health](http://localhost:8080/actuator/health) или [Swagger UI](http://localhost:8080/swagger-ui.html). [OpenAPI JSON](http://localhost:8080/v3/api-docs) доступен по отдельному URL.

По умолчанию API слушает `127.0.0.1:8080`, а опубликованный порт PostgreSQL — `127.0.0.1:5437`. Compose использует именованный том PostgreSQL. Обычная команда `docker compose down` остановит сервисы и сохранит этот том.

Учётная запись `BOOTSTRAP_ADMIN_USERNAME` создаётся при первом запуске с пустой таблицей пользователей. После первого входа смените временный пароль и войдите повторно. Swagger UI и схема открываются локально, а операции API проверяют JWT и роли. Для frontend задайте его origin в `CORS_ALLOWED_ORIGINS`, если он отличается от стандартных локальных origin.

## Тесты backend

Запустите PostgreSQL через Compose и создайте отдельную базу для тестов, например `docker compose exec postgres createdb -U postgres pet_hotel_test`. При другом `POSTGRES_USER` подставьте его в команду. Задайте `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`. По умолчанию тестовый профиль использует `jdbc:postgresql://localhost:5437/pet_hotel_test`. Затем выполните `mvn -pl backend -am test`. Тесты готовят данные в тестовой базе, поэтому указывайте только выделенную базу.

[Контракты API КР №3](docs/kr3-api.md)
