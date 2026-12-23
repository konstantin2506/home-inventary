package ru.homeinventory.item;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.link.ItemLink;
import ru.homeinventory.link.ItemLinkRepository;
import ru.homeinventory.link.LinkType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class RetirementServiceImpl implements RetirementService {

    private final ItemRepository items;
    private final ItemLinkRepository links;

    public RetirementServiceImpl(ItemRepository items, ItemLinkRepository links) {
        this.items = items;
        this.links = links;
    }

    @Override
    public RetirementOutcome releaseDependents(Item device) {
        List<Item> released = new ArrayList<>();
        List<Item> spareParts = new ArrayList<>();

        List<ItemLink> own = links.findByItemId(device.getId());
        List<UUID> ids = own.stream().map(ItemLink::getLinkedItemId).toList();
        Map<UUID, Item> byId = items.findAllById(ids).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity()));

        for (ItemLink link : own) {
            Item other = byId.get(link.getLinkedItemId());
            if (other == null) continue;

            if (link.getLinkType() == LinkType.BUNDLE_ACCESSORY) {
                // сломанный или списанный аксессуар остаётся таким же, просто отвязывается
                if (other.getStatus() == ItemStatus.ACTIVE || other.getStatus() == ItemStatus.SPARE) {
                    other.setStatus(ItemStatus.SPARE);
                    released.add(other);
                }
                other.setDetachedFromName(device.getName());
                other.setPowerUnitId(null);
                links.delete(link);
            } else if (other.getStatus() == ItemStatus.SPARE) {
                spareParts.add(other);
            }
        }

        device.setPowerUnitId(null);
        return new RetirementOutcome(released, spareParts);
    }
}
