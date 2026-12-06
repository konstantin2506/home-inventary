package ru.homeinventory.item;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ItemFilterSpecification {

    private ItemFilterSpecification() {
    }

    public static Specification<Item> of(ItemFilter f) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (f.roomId() != null) ps.add(cb.equal(root.get("roomId"), f.roomId()));
            if (f.storageUnitId() != null) ps.add(cb.equal(root.get("storageUnitId"), f.storageUnitId()));
            if (f.category() != null) ps.add(cb.equal(root.get("category"), f.category()));
            if (f.status() != null) {
                ps.add(cb.equal(root.get("status"), f.status()));
            } else if (!f.withArchived()) {
                ps.add(cb.notEqual(root.get("status"), ItemStatus.ARCHIVED));
            }
            if (f.onlyUnplaced()) ps.add(cb.isNull(root.get("storageUnitId")));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
