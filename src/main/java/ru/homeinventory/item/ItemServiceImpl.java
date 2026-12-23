package ru.homeinventory.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.common.PageResponse;
import ru.homeinventory.room.Room;
import ru.homeinventory.room.RoomRepository;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnit;
import ru.homeinventory.storage.StorageUnitRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ItemServiceImpl implements ItemService {

    static final int MAX_SPECS = 50;
    static final int MAX_SPEC_KEY = 100;
    static final int MAX_SPEC_VALUE = 500;

    private final ItemRepository items;
    private final StorageUnitRepository units;
    private final RoomRepository rooms;
    private final RetirementService retirement;

    public ItemServiceImpl(ItemRepository items, StorageUnitRepository units, RoomRepository rooms,
                           RetirementService retirement) {
        this.items = items;
        this.units = units;
        this.rooms = rooms;
        this.retirement = retirement;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ItemResponse> search(ItemFilter filter, Pageable pageable) {
        Page<Item> page = items.findAll(ItemFilterSpecification.of(filter), pageable);
        return new PageResponse<>(toResponses(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> getAll(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Item> found = new ArrayList<>(items.findAllById(ids));
        found.sort(Comparator.comparing(Item::getName, String.CASE_INSENSITIVE_ORDER));
        return toResponses(found);
    }

    @Override
    public ItemResponse create(ItemRequest request) {
        Item item = new Item();
        apply(item, request, true);
        return toResponse(items.saveAndFlush(item));
    }

    @Override
    public ItemResponse update(UUID id, ItemRequest request) {
        Item item = find(id);
        if (request.status() != null && request.status().isOutOfService() && !item.getStatus().isOutOfService()) {
            throw new BadRequestException("Чтобы отметить вещь сломанной или списанной, используйте «Сломался / Списать»");
        }
        apply(item, request, false);
        return toResponse(items.saveAndFlush(item));
    }

    @Override
    public ItemResponse changeStatus(UUID id, ItemStatus status) {
        Item item = find(id);
        if (status.isOutOfService() && !item.getStatus().isOutOfService()) {
            return retire(id, status).item();
        }
        item.setStatus(status);
        if (status.isOutOfService()) {
            item.setPowerUnitId(null);
        }
        return toResponse(items.saveAndFlush(item));
    }

    @Override
    public RetireResult retire(UUID id, ItemStatus target) {
        if (!target.isOutOfService()) {
            throw new BadRequestException("Списать можно только в статус «Сломано» или «Списано»");
        }
        Item item = find(id);
        RetirementOutcome outcome = item.getStatus().isOutOfService()
                ? new RetirementOutcome(List.of(), List.of())   // зависимые уже освобождены
                : retirement.releaseDependents(item);
        item.setStatus(target);
        item.setPowerUnitId(null);
        Item saved = items.saveAndFlush(item);
        return new RetireResult(toResponse(saved),
                toResponses(outcome.releasedAccessories()), toResponses(outcome.spareParts()));
    }

    @Override
    public ItemResponse place(UUID id, UUID storageUnitId) {
        Item item = find(id);
        if (storageUnitId == null) {
            item.setStorageUnitId(null);
        } else {
            StorageUnit unit = units.findById(storageUnitId)
                    .orElseThrow(() -> new NotFoundException("Место хранения не найдено"));
            item.setStorageUnitId(unit.getId());
            item.setRoomId(unit.getRoomId());
        }
        return toResponse(items.saveAndFlush(item));
    }

    @Override
    public ItemDeleteResult delete(UUID id) {
        Item item = find(id);
        RetirementOutcome outcome = retirement.releaseDependents(item);
        ItemDeleteResult result = new ItemDeleteResult(
                toResponses(outcome.releasedAccessories()), toResponses(outcome.spareParts()));
        items.delete(item);
        items.flush();
        return result;
    }

    // ------------------------------------------------------------------ helpers

    private Item find(UUID id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Вещь не найдена"));
    }

    private void apply(Item item, ItemRequest r, boolean isNew) {
        item.setName(r.name().trim());
        item.setBrand(blankToNull(r.brand()));
        item.setModel(blankToNull(r.model()));
        item.setCategory(r.category());

        ItemStatus status = r.status() != null ? r.status() : (isNew ? ItemStatus.ACTIVE : item.getStatus());
        item.setStatus(status);

        // место и комната: комната всегда согласована с местом хранения
        UUID roomId = r.roomId();
        if (r.storageUnitId() != null) {
            StorageUnit unit = units.findById(r.storageUnitId())
                    .orElseThrow(() -> new NotFoundException("Место хранения не найдено"));
            if (roomId != null && !roomId.equals(unit.getRoomId())) {
                throw new BadRequestException("Место хранения находится в другой комнате");
            }
            roomId = unit.getRoomId();
        } else if (roomId != null && !rooms.existsById(roomId)) {
            throw new NotFoundException("Комната не найдена");
        }
        item.setRoomId(roomId);
        item.setStorageUnitId(r.storageUnitId());
        item.setLocationNote(blankToNull(r.locationNote()));

        // узел питания: только POWER_STRIP; сломанные и списанные не подключаются
        UUID powerUnitId = r.powerUnitId();
        if (powerUnitId != null) {
            StorageUnit power = units.findById(powerUnitId)
                    .orElseThrow(() -> new NotFoundException("Узел питания не найден"));
            if (power.getType() != StorageType.POWER_STRIP) {
                throw new BadRequestException("Узел питания должен быть местом типа «Узел питания»");
            }
        }
        item.setPowerUnitId(status.isOutOfService() ? null : powerUnitId);

        item.setWidthMm(r.widthMm());
        item.setHeightMm(r.heightMm());
        item.setDepthMm(r.depthMm());
        item.setPowerWatts(r.powerWatts());

        if (r.purchaseDate() != null && r.warrantyUntil() != null && r.warrantyUntil().isBefore(r.purchaseDate())) {
            throw new BadRequestException("Гарантия не может заканчиваться раньше даты покупки");
        }
        item.setPurchaseDate(r.purchaseDate());
        item.setPrice(r.price());
        item.setStore(blankToNull(r.store()));
        item.setWarrantyUntil(r.warrantyUntil());
        item.setProductUrl(blankToNull(r.productUrl()));

        item.setSpecs(normalizeSpecs(r.specs()));
    }

    /** Обрезает пробелы, выбрасывает пары с пустым ключом или значением, проверяет лимиты. */
    static Map<String, String> normalizeSpecs(Map<String, String> raw) {
        Map<String, String> result = new LinkedHashMap<>();
        if (raw == null) {
            return result;
        }
        for (Map.Entry<String, String> e : raw.entrySet()) {
            String key = e.getKey() == null ? "" : e.getKey().trim();
            String value = e.getValue() == null ? "" : e.getValue().trim();
            if (key.isEmpty() || value.isEmpty()) {
                continue;
            }
            if (key.length() > MAX_SPEC_KEY) {
                throw new BadRequestException("Название параметра длиннее " + MAX_SPEC_KEY + " символов");
            }
            if (value.length() > MAX_SPEC_VALUE) {
                throw new BadRequestException("Значение параметра «" + key + "» длиннее " + MAX_SPEC_VALUE + " символов");
            }
            result.put(key, value);
        }
        if (result.size() > MAX_SPECS) {
            throw new BadRequestException("Не более " + MAX_SPECS + " характеристик");
        }
        return result;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private ItemResponse toResponse(Item item) {
        return toResponses(List.of(item)).get(0);
    }

    /** Подтягивает названия комнат, путь мест и узлов питания пачкой, без N+1. */
    private List<ItemResponse> toResponses(List<Item> list) {
        Set<UUID> roomIds = list.stream().map(Item::getRoomId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, String> roomNames = new HashMap<>();
        Map<UUID, StorageUnit> unitMap = new HashMap<>();
        if (!roomIds.isEmpty()) {
            for (Room r : rooms.findAllById(roomIds)) roomNames.put(r.getId(), r.getName());
            for (StorageUnit u : units.findByRoomIdIn(roomIds)) unitMap.put(u.getId(), u);
        }
        Set<UUID> missingPower = list.stream().map(Item::getPowerUnitId)
                .filter(id -> id != null && !unitMap.containsKey(id)).collect(Collectors.toSet());
        if (!missingPower.isEmpty()) {
            for (StorageUnit u : units.findAllById(missingPower)) unitMap.put(u.getId(), u);
        }
        return list.stream().map(i -> {
            StorageUnit power = i.getPowerUnitId() == null ? null : unitMap.get(i.getPowerUnitId());
            return new ItemResponse(i.getId(), i.getName(), i.getBrand(), i.getModel(), i.getCategory(), i.getStatus(),
                    i.getRoomId(), roomNames.get(i.getRoomId()),
                    i.getStorageUnitId(), path(i.getStorageUnitId(), unitMap), i.getLocationNote(),
                    i.getWidthMm(), i.getHeightMm(), i.getDepthMm(),
                    i.getPowerWatts(), i.getPowerUnitId(), power == null ? null : power.getName(),
                    i.getPurchaseDate(), i.getPrice(), i.getStore(), i.getWarrantyUntil(), i.getProductUrl(),
                    i.getSpecs(), i.getDetachedFromName());
        }).toList();
    }

    private static String path(UUID unitId, Map<UUID, StorageUnit> map) {
        Deque<String> parts = new ArrayDeque<>();
        UUID current = unitId;
        for (int guard = 0; current != null && guard < 50; guard++) {
            StorageUnit u = map.get(current);
            if (u == null) break;
            parts.addFirst(u.getName());
            current = u.getParentId();
        }
        return parts.isEmpty() ? null : String.join(" › ", parts);
    }
}
