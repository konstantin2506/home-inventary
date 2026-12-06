# Домашний инвентарь

## Запуск
    docker compose up -d --build
Открыть http://127.0.0.1:8080 . Проверка: http://127.0.0.1:8080/api/ping

Сборка идёт внутри Docker (образ gradle:8.10-jdk21), ставить Gradle и JDK локально не нужно.

## Локальная разработка
Нужны JDK 21 и Gradle 8.x (один раз: `gradle wrapper`, дальше `./gradlew`).

    docker compose up -d db   # на время разработки опубликуйте порт 5432 в compose
    ./gradlew bootRun         # слушает 127.0.0.1:8080
    ./gradlew test

## Структура
- `common/` — единый формат ошибок и обработчик исключений
- `web/` — REST-контроллеры
- `db/migration/` — миграции Flyway (Hibernate только валидирует схему)
- `static/` — фронтенд на Vanilla JS (роутинг по хэшу)

## Схема БД (V2)
- `rooms` → `storage_units` (дерево через `parent_id`, ON DELETE CASCADE)
- `items`: `room_id`, `storage_unit_id`, `power_unit_id` — все ON DELETE SET NULL (вещь не пропадает)
- `item_links`: `BUNDLE_ACCESSORY` / `COMPATIBLE_PART`, удаляются вместе с вещью
- Триггеры: `storage_units_guard` (та же комната, без циклов), `items_guard`
  (комната берётся из места, `power_unit_id` только на `POWER_STRIP`), `set_updated_at`

## API: комнаты и места хранения (Этап 2)
| Метод | Путь | Назначение |
|---|---|---|
| GET/POST | `/api/rooms` | список (со счётчиками) / создать |
| GET/PUT/DELETE | `/api/rooms/{id}` | получить / изменить / удалить |
| GET | `/api/rooms/{id}/delete-impact` | что затронет удаление |
| GET | `/api/rooms/{roomId}/storage-tree` | дерево мест комнаты |
| POST | `/api/rooms/{roomId}/storage-units` | создать место (`parentId` — вложенное) |
| GET/PUT/DELETE | `/api/storage-units/{id}` | получить / изменить / удалить (вложенные каскадом) |
| POST | `/api/storage-units/{id}/move` | перенести (`{"parentId": null}` — в корень) |
| GET | `/api/storage-units/{id}/delete-impact` | сколько мест и вещей затронет удаление |

Сервисы описаны интерфейсами (`RoomService`, `StorageUnitService`), контроллеры зависят только от них.

## API: вещи (Этап 3)
| Метод | Путь | Назначение |
|---|---|---|
| GET | `/api/items?roomId&storageUnitId&category&status&unplaced&includeArchived&page&size&sort` | список, по умолчанию без `ARCHIVED` |
| GET/PUT/DELETE | `/api/items/{id}` | карточка / изменить / удалить |
| POST | `/api/items` | создать (размеры в мм, мощность в Вт, цена в ₽, `specs` — объект «параметр → значение») |
| POST | `/api/items/{id}/status` | сменить статус (`BROKEN`/`ARCHIVED` снимают питание; полный сценарий — Этап 4) |
| POST | `/api/items/{id}/place` | положить в место (`{"storageUnitId": null}` — убрать из места) |

Комната вещи всегда берётся из выбранного места хранения. `power_unit_id` принимает только места типа `POWER_STRIP`.
