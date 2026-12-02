# Pet Hotel API для КР №3

## Вход из React

1. Выполните `GET /api/auth/csrf` с `credentials: 'include'`. Ответ содержит `headerName` и `token`.
2. Выполните `POST /api/auth/login` с JSON `username` и `password`, отправьте выданный CSRF-заголовок и включите cookie через `credentials: 'include'`.
3. Для защищённых запросов передавайте `Authorization: Bearer <accessToken>`. После первого входа при `mustChangePassword=true` вызовите `POST /api/auth/change-password` и войдите заново.
4. Для `POST /api/auth/refresh` и `POST /api/auth/logout` отправляйте CSRF-заголовок и cookie. При разработке используйте одинаковое имя хоста для frontend и API, например `localhost` в обоих URL.

В любом HTTP-ответе доступен заголовок `X-Correlation-ID`. Клиент может передать свой UUID в одноимённом заголовке. CORS разрешает чтение `X-Correlation-ID` и `Content-Disposition` для настроенных origin.

## Бронирования и массовые операции

Список `GET /api/bookings` принимает `archived`, `search`, `status`, `enclosureId`, `specialCare`, `stage`, `tag`, `priceComparison` и `price`. Для цены передавайте оба поля. Операции сравнения: `EQ`, `GT`, `GTE`, `LT`, `LTE`. В сортировке допустимы `startDate`, `createdAt` и `totalPrice`. Нумерация страниц начинается с 0, максимальный размер страницы — 100. Массив находится в `content`, метаданные `size`, `number`, `totalElements`, `totalPages` — в объекте `page`.

`POST /api/bookings/bulk` доступен `MANAGER` и `ADMIN` и принимает до 100 UUID. Операции: `ARCHIVE`, `RESTORE`, `CHANGE_STATUS`, `ADD_TAG`, `REMOVE_TAG`. Для смены статуса передайте `status`, для операций с тегом — `tag`.

~~~json
{"ids":["62cd50de-f236-4e42-9aaa-9cb11ea9df15"],"operation":"ADD_TAG","tag":"витамины"}
~~~

Ответ `200` содержит `successful` с UUID успешных операций и `errors` с объектами `{id,status,message}`. Каждое бронирование обрабатывается в отдельной транзакции. Для архива действуют те же правила, что для одиночных операций.

Для создания бронирования используйте `GET /api/enclosures/available?petId=1&startDate=2027-01-15&endDate=2027-01-18`. API возвращает активные вольеры, подходящие по размеру и свободные на выбранные даты. При сохранении backend повторно проверяет занятость. Даты в запросе передаются как `YYYY-MM-DD`.

## Владельцы

В `fullName` передайте имя и фамилию через пробел. Третьим словом можно добавить отчество. Максимальная длина — 50 символов. В `phone` можно отправить `8 999 123-45-67`, `+7 (999) 123-45-67` или номер слитно. При записи backend сохраняет цифры и проверяет телефон на дубликаты с учётом ранее сохранённых номеров с начальным плюсом.

## CSV

| Метод | URL | Доступ |
|---|---|---|
| GET | `/api/bookings/export` | Все три роли |
| POST | `/api/bookings/import/preview?mode=CREATE_ONLY` | MANAGER, ADMIN |
| POST | `/api/bookings/import/apply?mode=CREATE_ONLY` | MANAGER, ADMIN |

Экспорт использует те же фильтры и сортировку, что список. Параметры `page` и `size` не ограничивают выгрузку. При импорте отправьте `multipart/form-data` с полем `file`. Допустим CSV UTF‑8 с запятыми, до 2 МБ и 5 000 строк данных.

~~~csv
code,petId,enclosureId,startDate,endDate,specialCare,comment
,1,1,2027-01-15,2027-01-18,false,"Просьба владельца, позвонить утром"
~~~

В режиме `CREATE_ONLY` оставьте `code` пустым. Для `UPDATE_BY_CODE` передайте существующий код бронирования и ID его питомца. Обновляются вольер, даты, особый уход и комментарий. Цена пересчитывается по правилам обычного изменения, а экспортируемые статус, этап, цена и архивный признак служат для справки.

Preview возвращает `validRows`, `invalidRows` и `errors` с номером записи CSV и причиной. Номера учитывают заголовок как первую запись. Preview не пишет в базу. После подтверждения отправьте тот же файл в apply. Apply проверяет его заново, применяет корректные строки по отдельности и возвращает `created`, `updated` и ошибки. План учитывает доступность на момент проверки и пересечения между строками файла. Если данные изменились между проверкой и записью, строка может вернуться с ошибкой.

## Заметки

Базовый путь — `/api/bookings/{bookingId}/notes`. Список и карточка `/{noteId}` доступны всем трём ролям. Создание через `POST`, изменение через `PUT /{noteId}` и удаление через `DELETE /{noteId}` доступны `MANAGER` и `ADMIN`. Автор берётся из текущего пользователя и сохраняется при редактировании. При чтении закреплённые заметки идут первыми.

~~~json
{"body":"Позвонить владельцу утром","pinned":true}
~~~

## Аналитика и аудит

- `GET /api/analytics/summary` доступен всем трём ролям. Возвращает `total`, `active`, `archived`, `specialCare`, `averagePrice`, `byEnclosure`, `byStatus` и `byStage`. Цена рассчитана по сохранённым суммам бронирований. Для пустой выборки `averagePrice` равна `null`.
- `GET /api/admin/audit` доступен только `ADMIN`. Поддерживает текстовый `search`, точный `correlationId`, `page`, `size` и `sort`. Сортировать можно по `occurredAt`, `actorUsername`, `eventType`, `entityType`, `entityId`. По умолчанию новые записи идут первыми. Журнал включает успешные входы и важные изменения. Записи содержат данные события и идентификаторы, без паролей, токенов и содержимого заметок.
