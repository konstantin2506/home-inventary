package ru.homeinventory.item;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID>, JpaSpecificationExecutor<Item> {

    List<Item> findByRoomIdAndStatus(UUID roomId, ItemStatus status);

    List<Item> findByPowerUnitIdInAndStatus(Collection<UUID> powerUnitIds, ItemStatus status);

    List<Item> findByStatus(ItemStatus status);
}
