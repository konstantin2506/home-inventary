package ru.homeinventory.storage;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StorageTreeBuilderTest {

    private static StorageUnit unit(UUID id, UUID parent, String name) {
        StorageUnit u = new StorageUnit();
        u.setId(id);
        u.setParentId(parent);
        u.setName(name);
        u.setType(StorageType.SHELF);
        return u;
    }

    @Test
    void buildsNestedTreeSortedByName() {
        UUID cabinet = UUID.randomUUID(), shelf2 = UUID.randomUUID(), shelf1 = UUID.randomUUID(), desk = UUID.randomUUID();
        List<StorageNode> roots = StorageTreeBuilder.build(List.of(
                unit(shelf2, cabinet, "Полка 2"),
                unit(cabinet, null, "Шкаф"),
                unit(shelf1, cabinet, "Полка 1"),
                unit(desk, null, "Стол")),
                Map.of(shelf1, 3L));

        assertEquals(List.of("Стол", "Шкаф"), roots.stream().map(StorageNode::name).toList());
        StorageNode cab = roots.get(1);
        assertEquals(List.of("Полка 1", "Полка 2"), cab.children().stream().map(StorageNode::name).toList());
        assertEquals(3L, cab.children().get(0).itemCount());
        assertEquals(0L, cab.children().get(1).itemCount());
    }

    @Test
    void emptyListGivesEmptyTree() {
        assertEquals(0, StorageTreeBuilder.build(List.of(), Map.of()).size());
    }
}
