-- =====================================================================
-- Этап 1. Основная схема: rooms, storage_units, items, item_links
-- Единицы: размеры — мм, мощность — Вт, цена — RUB, даты — DATE.
-- Перечисления хранятся как VARCHAR + CHECK (проще для JPA, чем enum-типы PG).
-- =====================================================================

-- ---------- общий триггер updated_at ----------
CREATE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ---------- rooms ----------
CREATE TABLE rooms (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                  VARCHAR(100) NOT NULL CHECK (btrim(name) <> ''),
    room_max_power_watts  INTEGER CHECK (room_max_power_watts > 0),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_rooms_name ON rooms (lower(btrim(name)));
CREATE TRIGGER trg_rooms_updated BEFORE UPDATE ON rooms
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------- storage_units ----------
-- Удаление комнаты или родителя каскадно удаляет вложенные места.
-- Вещи при этом не удаляются (см. items.storage_unit_id ON DELETE SET NULL).
CREATE TABLE storage_units (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id          UUID NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    parent_id        UUID REFERENCES storage_units (id) ON DELETE CASCADE,
    type             VARCHAR(20) NOT NULL CHECK (type IN (
                         'CABINET', 'SHELF', 'DRAWER', 'DESK', 'APPLIANCE_TOP',
                         'SANITARY_ZONE', 'POWER_STRIP', 'BOX', 'OTHER')),
    name             VARCHAR(150) NOT NULL CHECK (btrim(name) <> ''),
    note             TEXT,
    max_power_watts  INTEGER CHECK (max_power_watts > 0),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_storage_not_own_parent CHECK (parent_id IS NULL OR parent_id <> id)
);
CREATE INDEX ix_storage_units_room   ON storage_units (room_id);
CREATE INDEX ix_storage_units_parent ON storage_units (parent_id);
CREATE INDEX ix_storage_units_type   ON storage_units (type);

-- Защита иерархии: родитель в той же комнате, комнату менять нельзя, циклов нет.
CREATE FUNCTION storage_units_guard() RETURNS trigger AS $$
DECLARE
    parent_room UUID;
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.room_id <> OLD.room_id THEN
        RAISE EXCEPTION 'Место хранения нельзя переносить в другую комнату';
    END IF;

    IF NEW.parent_id IS NOT NULL THEN
        SELECT room_id INTO parent_room FROM storage_units WHERE id = NEW.parent_id;
        IF parent_room IS DISTINCT FROM NEW.room_id THEN
            RAISE EXCEPTION 'Родительское место должно быть в той же комнате';
        END IF;

        IF TG_OP = 'UPDATE' AND NEW.parent_id IS DISTINCT FROM OLD.parent_id THEN
            IF EXISTS (
                WITH RECURSIVE ancestors AS (
                    SELECT id, parent_id FROM storage_units WHERE id = NEW.parent_id
                    UNION ALL
                    SELECT s.id, s.parent_id FROM storage_units s
                    JOIN ancestors a ON s.id = a.parent_id
                )
                SELECT 1 FROM ancestors WHERE id = NEW.id
            ) THEN
                RAISE EXCEPTION 'Цикл во вложенности мест хранения';
            END IF;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_storage_units_guard BEFORE INSERT OR UPDATE ON storage_units
    FOR EACH ROW EXECUTE FUNCTION storage_units_guard();
CREATE TRIGGER trg_storage_units_updated BEFORE UPDATE ON storage_units
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------- items ----------
-- Удаление комнаты / места / узла питания НЕ удаляет вещь: ссылки обнуляются.
CREATE TABLE items (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                VARCHAR(200) NOT NULL CHECK (btrim(name) <> ''),
    brand               VARCHAR(100),
    model               VARCHAR(150),
    category            VARCHAR(20) NOT NULL CHECK (category IN (
                            'FURNITURE', 'APPLIANCE', 'PLUMBING_FIXTURE', 'LIGHTING',
                            'GADGET', 'CHARGER_PSU', 'POWER_STRIP', 'CONSUMABLE_PART', 'OTHER')),
    status              VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
                            CHECK (status IN ('ACTIVE', 'SPARE', 'BROKEN', 'ARCHIVED')),

    room_id             UUID REFERENCES rooms (id) ON DELETE SET NULL,
    storage_unit_id     UUID REFERENCES storage_units (id) ON DELETE SET NULL,
    location_note       TEXT,

    width_mm            INTEGER CHECK (width_mm  >= 0),
    height_mm           INTEGER CHECK (height_mm >= 0),
    depth_mm            INTEGER CHECK (depth_mm  >= 0),

    power_watts         INTEGER CHECK (power_watts >= 0),
    power_unit_id       UUID REFERENCES storage_units (id) ON DELETE SET NULL,

    purchase_date       DATE,
    price               NUMERIC(12, 2) CHECK (price >= 0),
    store               VARCHAR(200),
    warranty_until      DATE,
    product_url         TEXT,

    specs               JSONB NOT NULL DEFAULT '{}'::jsonb
                            CHECK (jsonb_typeof(specs) = 'object'),

    -- «Осталось от: ...» — заполняется при освобождении аксессуара сломанного устройства
    detached_from_name  VARCHAR(200),

    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_items_room      ON items (room_id);
CREATE INDEX ix_items_storage   ON items (storage_unit_id);
CREATE INDEX ix_items_power     ON items (power_unit_id);
CREATE INDEX ix_items_status    ON items (status);
CREATE INDEX ix_items_category  ON items (category);
CREATE INDEX ix_items_purchase  ON items (purchase_date);
CREATE INDEX ix_items_specs     ON items USING GIN (specs jsonb_path_ops);

-- Согласованность: комната вещи берётся из места хранения; узел питания — только POWER_STRIP.
-- Проверки выполняются лишь при вставке или изменении самого поля, чтобы не мешать
-- каскадным действиям ON DELETE SET NULL.
CREATE FUNCTION items_guard() RETURNS trigger AS $$
DECLARE
    unit_room UUID;
    unit_type VARCHAR(20);
BEGIN
    IF NEW.storage_unit_id IS NOT NULL
       AND (TG_OP = 'INSERT' OR NEW.storage_unit_id IS DISTINCT FROM OLD.storage_unit_id) THEN
        SELECT room_id INTO unit_room FROM storage_units WHERE id = NEW.storage_unit_id;
        IF unit_room IS NULL THEN
            RAISE EXCEPTION 'Место хранения не найдено';
        END IF;
        NEW.room_id := unit_room;
    END IF;

    IF NEW.power_unit_id IS NOT NULL
       AND (TG_OP = 'INSERT' OR NEW.power_unit_id IS DISTINCT FROM OLD.power_unit_id) THEN
        SELECT type INTO unit_type FROM storage_units WHERE id = NEW.power_unit_id;
        IF unit_type IS DISTINCT FROM 'POWER_STRIP' THEN
            RAISE EXCEPTION 'power_unit_id должен указывать на место типа POWER_STRIP';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_items_guard BEFORE INSERT OR UPDATE ON items
    FOR EACH ROW EXECUTE FUNCTION items_guard();
CREATE TRIGGER trg_items_updated BEFORE UPDATE ON items
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------- item_links ----------
-- item_id — основное устройство, linked_item_id — аксессуар или расходник.
-- Связи удаляются вместе с вещью. Перевод BUNDLE_ACCESSORY в SPARE при удалении
-- устройства делает сервис (Этап 4) ДО удаления.
CREATE TABLE item_links (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id         UUID NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    linked_item_id  UUID NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    link_type       VARCHAR(20) NOT NULL CHECK (link_type IN ('BUNDLE_ACCESSORY', 'COMPATIBLE_PART')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_link_not_self CHECK (item_id <> linked_item_id),
    CONSTRAINT ux_item_links UNIQUE (item_id, linked_item_id, link_type)
);
CREATE INDEX ix_item_links_linked ON item_links (linked_item_id);
-- Комплектный аксессуар принадлежит только одному устройству
CREATE UNIQUE INDEX ux_item_links_bundle_owner ON item_links (linked_item_id)
    WHERE link_type = 'BUNDLE_ACCESSORY';
