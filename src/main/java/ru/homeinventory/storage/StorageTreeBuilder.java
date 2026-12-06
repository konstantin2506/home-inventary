package ru.homeinventory.storage;

import java.util.*;

/** Собирает дерево из плоского списка мест. Чистая функция, легко тестируется. */
public final class StorageTreeBuilder {

    private StorageTreeBuilder() {
    }

    public static List<StorageNode> build(List<StorageUnit> units, Map<UUID, Long> itemCounts) {
        Map<UUID, StorageNode> nodes = new LinkedHashMap<>();
        for (StorageUnit u : units) {
            nodes.put(u.getId(), new StorageNode(u.getId(), u.getParentId(), u.getName(), u.getType(),
                    u.getNote(), u.getMaxPowerWatts(), itemCounts.getOrDefault(u.getId(), 0L),
                    new ArrayList<>()));
        }
        List<StorageNode> roots = new ArrayList<>();
        for (StorageNode node : nodes.values()) {
            StorageNode parent = node.parentId() == null ? null : nodes.get(node.parentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.children().add(node);
            }
        }
        sortRecursively(roots);
        return roots;
    }

    private static void sortRecursively(List<StorageNode> list) {
        list.sort(Comparator.comparing(StorageNode::name, String.CASE_INSENSITIVE_ORDER));
        for (StorageNode n : list) {
            sortRecursively(n.children());
        }
    }
}
