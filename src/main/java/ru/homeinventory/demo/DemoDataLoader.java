package ru.homeinventory.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import ru.homeinventory.item.*;
import ru.homeinventory.link.ItemLinkService;
import ru.homeinventory.link.LinkRequest;
import ru.homeinventory.link.LinkType;
import ru.homeinventory.room.RoomRequest;
import ru.homeinventory.room.RoomResponse;
import ru.homeinventory.room.RoomService;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnitRequest;
import ru.homeinventory.storage.StorageUnitResponse;
import ru.homeinventory.storage.StorageUnitService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Демо-данные для знакомства с приложением. Включается профилем {@code demo}
 * (см. docker-compose.demo.yml) и срабатывает, только если в базе ещё нет комнат.
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final RoomService rooms;
    private final StorageUnitService storage;
    private final ItemService items;
    private final ItemLinkService links;
    private RoomResponse currentRoom;   // комната для вещей без места хранения

    public DemoDataLoader(RoomService rooms, StorageUnitService storage, ItemService items, ItemLinkService links) {
        this.rooms = rooms;
        this.storage = storage;
        this.items = items;
        this.links = links;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!rooms.findAll().isEmpty()) {
            log.info("Демо-данные пропущены: в базе уже есть комнаты");
            return;
        }

        // ---------- Ванная ----------
        RoomResponse bath = rooms.create(new RoomRequest("Ванная", 2000));
        currentRoom = bath;
        StorageUnitResponse cabinet = unit(bath, "Шкаф", StorageType.CABINET, null, null, null);
        StorageUnitResponse shelf1 = unit(bath, "Полка 1", StorageType.SHELF, cabinet, null, null);
        StorageUnitResponse shelf2 = unit(bath, "Полка 2", StorageType.SHELF, cabinet, null, null);
        StorageUnitResponse sink = unit(bath, "Раковина", StorageType.SANITARY_ZONE, null, null, null);
        unit(bath, "Крышка стиральной машины", StorageType.APPLIANCE_TOP, null, "Сюда кладу полотенца", null);
        StorageUnitResponse mirrorSocket = unit(bath, "Розетка у зеркала", StorageType.POWER_STRIP, null, null, 1000);

        ItemResponse faucet = item("Смеситель для раковины", "Grohe", "Eurosmart", ItemCategory.PLUMBING_FIXTURE,
                ItemStatus.ACTIVE, sink, null, null, "8490", LocalDate.of(2021, 3, 12),
                specs("Картридж", "35 мм", "Аэратор", "M24x1", "Подводка", "гибкая 50 см"));
        ItemResponse cartridge = item("Картридж для смесителя 35 мм", null, null, ItemCategory.CONSUMABLE_PART,
                ItemStatus.SPARE, shelf1, null, null, "690", LocalDate.of(2021, 3, 12), specs("Картридж", "35 мм"));
        links.add(faucet.id(), new LinkRequest(cartridge.id(), LinkType.COMPATIBLE_PART));
        item("Стиральная машина", "Bosch", "WAN2427", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, null, 2200, null,
                "45990", LocalDate.of(2020, 9, 1), specs("Загрузка", "7 кг"));
        item("Фен", "Philips", "BHD", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, shelf2, 1600, mirrorSocket,
                "2990", LocalDate.of(2022, 11, 20), specs());

        // ---------- Кабинет ----------
        RoomResponse office = rooms.create(new RoomRequest("Кабинет", 3000));
        currentRoom = office;
        StorageUnitResponse desk = unit(office, "Стол", StorageType.DESK, null, null, null);
        StorageUnitResponse strip = unit(office, "Пилот под столом", StorageType.POWER_STRIP, desk, null, 2500);
        StorageUnitResponse chandelier = unit(office, "Люстра", StorageType.OTHER, null, null, null);
        StorageUnitResponse socket1 = unit(office, "Цоколь 1", StorageType.POWER_STRIP, chandelier, null, 60);

        ItemResponse laptop = item("Ноутбук", "Lenovo", "ThinkPad T14", ItemCategory.GADGET, ItemStatus.ACTIVE,
                desk, 65, strip, "74990", LocalDate.of(2023, 2, 14), specs("Разъём", "USB-C"));
        ItemResponse charger = item("Зарядное устройство 65 Вт", "Lenovo", null, ItemCategory.CHARGER_PSU,
                ItemStatus.ACTIVE, desk, null, null, "3290", LocalDate.of(2023, 2, 14), specs("Разъём", "USB-C"));
        links.add(laptop.id(), new LinkRequest(charger.id(), LinkType.BUNDLE_ACCESSORY));
        item("Монитор", "Dell", "U2723QE", ItemCategory.GADGET, ItemStatus.ACTIVE, desk, 40, strip,
                "52990", LocalDate.of(2022, 6, 3), specs("Диагональ", "27 дюймов"));
        item("Лампа E27 тёплая", "Philips", null, ItemCategory.CONSUMABLE_PART, ItemStatus.ACTIVE, chandelier, 9, socket1,
                "250", LocalDate.of(2024, 1, 10), specs("Цоколь", "E27", "Цветовая температура", "2700K"));
        item("Лампа E27 тёплая (запас)", "Philips", null, ItemCategory.CONSUMABLE_PART, ItemStatus.SPARE, desk, 9, null,
                "250", LocalDate.of(2024, 1, 10), specs("Цоколь", "E27", "Цветовая температура", "2700K"));

        // ---------- Кухня ----------
        RoomResponse kitchen = rooms.create(new RoomRequest("Кухня", 3500));
        currentRoom = kitchen;
        StorageUnitResponse hobSocket = unit(kitchen, "Розетка у плиты", StorageType.POWER_STRIP, null, null, 3500);
        StorageUnitResponse spots = unit(kitchen, "Споты над столом", StorageType.POWER_STRIP, null, null, 50);
        StorageUnitResponse shelf = unit(kitchen, "Полка над мойкой", StorageType.SHELF, null, null, null);

        item("Чайник", "Bosch", "TWK", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, shelf, 2200, hobSocket,
                "3490", LocalDate.of(2021, 8, 9), specs());
        item("Микроволновая печь", "Samsung", "MS23", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, null, 1000, hobSocket,
                "7990", LocalDate.of(2019, 5, 17), specs());
        item("Лампа GU10 5 Вт", "Osram", null, ItemCategory.CONSUMABLE_PART, ItemStatus.ACTIVE, null, 5, spots,
                "190", LocalDate.of(2024, 3, 1), specs("Цоколь", "GU10", "Цветовая температура", "4000K"));
        item("Лампа GU10 5 Вт (запас)", "Osram", null, ItemCategory.CONSUMABLE_PART, ItemStatus.SPARE, shelf, 5, null,
                "190", LocalDate.of(2024, 3, 1), specs("Цоколь", "GU10", "Цветовая температура", "4000K"));

        log.info("Демо-данные созданы: 3 комнаты, места хранения, вещи и связи");
    }

    private StorageUnitResponse unit(RoomResponse room, String name, StorageType type, StorageUnitResponse parent,
                                     String note, Integer maxWatts) {
        return storage.create(room.id(), new StorageUnitRequest(name, type, parent == null ? null : parent.id(), note, maxWatts));
    }

    private ItemResponse item(String name, String brand, String model, ItemCategory category, ItemStatus status,
                              StorageUnitResponse place, Integer watts, StorageUnitResponse power,
                              String price, LocalDate bought, Map<String, String> specs) {
        UUID placeId = place == null ? null : place.id();
        UUID roomId = place == null && currentRoom != null ? currentRoom.id() : null;
        return items.create(new ItemRequest(name, brand, model, category, status, roomId, placeId, null,
                null, null, null, watts, power == null ? null : power.id(),
                bought, new BigDecimal(price), null, null, null, specs));
    }

    private static Map<String, String> specs(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }
}
