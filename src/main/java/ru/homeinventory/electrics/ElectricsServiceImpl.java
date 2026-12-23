package ru.homeinventory.electrics;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.item.*;
import ru.homeinventory.room.Room;
import ru.homeinventory.room.RoomRepository;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnit;
import ru.homeinventory.storage.StorageUnitRepository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Правила расчёта:
 * <ul>
 *   <li>считаются только вещи со статусом ACTIVE;</li>
 *   <li>нагрузка комнаты = сумма power_watts активных вещей комнаты (с узлом питания и без);</li>
 *   <li>нагрузка узла = сумма power_watts активных вещей, подключённых к узлу;</li>
 *   <li>power_watts вещи — её полная мощность (число ламп не умножается).</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class ElectricsServiceImpl implements ElectricsService {

    private final RoomRepository rooms;
    private final StorageUnitRepository units;
    private final ItemRepository items;
    private final ItemService itemService;

    public ElectricsServiceImpl(RoomRepository rooms, StorageUnitRepository units,
                                ItemRepository items, ItemService itemService) {
        this.rooms = rooms;
        this.units = units;
        this.items = items;
        this.itemService = itemService;
    }

    @Override
    public RoomElectrics forRoom(UUID roomId) {
        Room room = rooms.findById(roomId).orElseThrow(() -> new NotFoundException("Комната не найдена"));
        List<StorageUnit> roomUnits = units.findByRoomIdOrderByNameAsc(roomId);
        Map<UUID, StorageUnit> unitMap = roomUnits.stream()
                .collect(Collectors.toMap(StorageUnit::getId, u -> u));
        List<StorageUnit> nodeUnits = roomUnits.stream().filter(u -> u.getType() == StorageType.POWER_STRIP).toList();

        List<Item> activeInRoom = items.findByRoomIdAndStatus(roomId, ItemStatus.ACTIVE);
        List<Item> onNodes = nodeUnits.isEmpty() ? List.of()
                : items.findByPowerUnitIdInAndStatus(nodeUnits.stream().map(StorageUnit::getId).toList(), ItemStatus.ACTIVE);
        List<Item> spareCandidates = items.findByStatus(ItemStatus.SPARE);

        Set<UUID> ids = new HashSet<>();
        activeInRoom.forEach(i -> ids.add(i.getId()));
        onNodes.forEach(i -> ids.add(i.getId()));
        spareCandidates.forEach(i -> ids.add(i.getId()));
        Map<UUID, ItemResponse> byId = new HashMap<>();
        itemService.getAll(ids).forEach(r -> byId.put(r.id(), r));

        // нагрузка комнаты
        long total = activeInRoom.stream().map(i -> byId.get(i.getId())).filter(Objects::nonNull)
                .mapToLong(ElectricsServiceImpl::watts).sum();

        // узлы
        Map<UUID, List<ElectricItem>> itemsByNode = new HashMap<>();
        for (Item i : onNodes) {
            ItemResponse r = byId.get(i.getId());
            if (r != null) itemsByNode.computeIfAbsent(i.getPowerUnitId(), k -> new ArrayList<>()).add(ElectricItem.from(r));
        }
        List<PowerNode> nodes = new ArrayList<>();
        for (StorageUnit u : nodeUnits) {
            List<ElectricItem> list = itemsByNode.getOrDefault(u.getId(), List.of());
            long nodeTotal = list.stream().mapToLong(e -> e.powerWatts() == null ? 0 : e.powerWatts()).sum();
            nodes.add(new PowerNode(u.getId(), u.getName(), path(u.getId(), unitMap), u.getMaxPowerWatts(),
                    nodeTotal, LoadCalculator.percent(nodeTotal, u.getMaxPowerWatts()),
                    LoadCalculator.status(nodeTotal, u.getMaxPowerWatts()), list));
        }

        // потребители без узла питания
        List<ElectricItem> unconnected = activeInRoom.stream()
                .filter(i -> i.getPowerUnitId() == null)
                .map(i -> byId.get(i.getId())).filter(Objects::nonNull)
                .filter(r -> r.powerWatts() != null && r.powerWatts() > 0)
                .map(ElectricItem::from).toList();

        // освещение: светильники и лампы (с цоколем) в комнате
        List<ElectricItem> lighting = activeInRoom.stream()
                .map(i -> byId.get(i.getId())).filter(Objects::nonNull)
                .map(ElectricItem::from).filter(ElectricsServiceImpl::isLighting).toList();

        return new RoomElectrics(room.getId(), room.getName(), room.getRoomMaxPowerWatts(), total,
                LoadCalculator.percent(total, room.getRoomMaxPowerWatts()),
                LoadCalculator.status(total, room.getRoomMaxPowerWatts()),
                nodes, unconnected, lighting, spareHints(lighting, spareCandidates, byId));
    }

    /** Для каждого цоколя, который встречается в освещении комнаты, ищем запасные лампы в резерве. */
    private static List<SpareLampHint> spareHints(List<ElectricItem> lighting, List<Item> spareCandidates,
                                                  Map<UUID, ItemResponse> byId) {
        Map<String, Long> used = new LinkedHashMap<>();
        for (ElectricItem e : lighting) {
            if (e.socket() != null) used.merge(normalize(e.socket()), 1L, Long::sum);
        }
        Map<String, List<ElectricItem>> spareBySocket = new HashMap<>();
        for (Item i : spareCandidates) {
            ItemResponse r = byId.get(i.getId());
            if (r == null) continue;
            ElectricItem e = ElectricItem.from(r);
            if (isSpareLamp(e)) spareBySocket.computeIfAbsent(normalize(e.socket()), k -> new ArrayList<>()).add(e);
        }
        List<SpareLampHint> hints = new ArrayList<>();
        for (Map.Entry<String, Long> u : used.entrySet()) {
            List<ElectricItem> spare = spareBySocket.get(u.getKey());
            if (spare != null && !spare.isEmpty()) {
                hints.add(new SpareLampHint(spare.get(0).socket(), u.getValue(), spare));
            }
        }
        return hints;
    }

    static boolean isLighting(ElectricItem e) {
        return e.category() == ItemCategory.LIGHTING
                || (e.category() == ItemCategory.CONSUMABLE_PART && e.socket() != null);
    }

    static boolean isSpareLamp(ElectricItem e) {
        return e.status() == ItemStatus.SPARE && e.socket() != null
                && (e.category() == ItemCategory.CONSUMABLE_PART || e.category() == ItemCategory.LIGHTING);
    }

    private static String normalize(String socket) {
        return socket.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private static long watts(ItemResponse r) {
        return r.powerWatts() == null ? 0 : r.powerWatts();
    }

    private static String path(UUID unitId, Map<UUID, StorageUnit> map) {
        Deque<String> parts = new ArrayDeque<>();
        UUID cur = unitId;
        for (int guard = 0; cur != null && guard < 50; guard++) {
            StorageUnit u = map.get(cur);
            if (u == null) break;
            parts.addFirst(u.getName());
            cur = u.getParentId();
        }
        return String.join(" › ", parts);
    }
}
