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
