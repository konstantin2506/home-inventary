package ru.homeinventory.item;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.link.ItemLink;
import ru.homeinventory.link.ItemLinkRepository;

import java.util.UUID;

@Service
@Transactional
public class ReplaceServiceImpl implements ReplaceService {

    private final ItemRepository items;
    private final ItemService itemService;
    private final ItemLinkRepository links;

    public ReplaceServiceImpl(ItemRepository items, ItemService itemService, ItemLinkRepository links) {
        this.items = items;
        this.itemService = itemService;
        this.links = links;
    }

    @Override
    public ItemResponse replace(UUID oldId, UUID spareId) {
        Item old = find(oldId);
        Item spare = find(spareId);
        if (old.getStatus() != ItemStatus.ACTIVE || spare.getStatus() != ItemStatus.SPARE) {
            throw new BadRequestException("Заменить можно используемую вещь на вещь из резерва");
        }
        UUID room = old.getRoomId(), place = old.getStorageUnitId(), power = old.getPowerUnitId();
        itemService.retire(oldId, ItemStatus.ARCHIVED);

        spare.setStatus(ItemStatus.ACTIVE);
        spare.setRoomId(room);
        spare.setStorageUnitId(place);
        spare.setPowerUnitId(power);
        items.saveAndFlush(spare);

        // новая деталь наследует привязки к устройствам
        for (ItemLink l : links.findByLinkedItemId(oldId)) {
            if (!links.existsByItemIdAndLinkedItemIdAndLinkType(l.getItemId(), spareId, l.getLinkType())) {
                ItemLink copy = new ItemLink();
                copy.setItemId(l.getItemId());
                copy.setLinkedItemId(spareId);
                copy.setLinkType(l.getLinkType());
                links.delete(l);
                links.flush();
                links.save(copy);
            }
        }
        return itemService.get(spareId);
    }

    private Item find(UUID id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Вещь не найдена"));
    }
}
