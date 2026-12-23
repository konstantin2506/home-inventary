package ru.homeinventory.link;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ItemLinkRepository extends JpaRepository<ItemLink, UUID> {

    /** Связи, где вещь — основное устройство. */
    List<ItemLink> findByItemId(UUID itemId);

    /** Связи, где вещь — аксессуар или расходник. */
    List<ItemLink> findByLinkedItemId(UUID linkedItemId);

    boolean existsByItemIdAndLinkedItemIdAndLinkType(UUID itemId, UUID linkedItemId, LinkType linkType);

    boolean existsByLinkedItemIdAndLinkType(UUID linkedItemId, LinkType linkType);
}
