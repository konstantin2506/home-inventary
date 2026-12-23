package ru.homeinventory.link;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.common.ConflictException;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.item.Item;
import ru.homeinventory.item.ItemRepository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class ItemLinkServiceImpl implements ItemLinkService {

    private final ItemLinkRepository links;
    private final ItemRepository items;

    public ItemLinkServiceImpl(ItemLinkRepository links, ItemRepository items) {
        this.links = links;
        this.items = items;
    }

    @Override
    @Transactional(readOnly = true)
    public ItemLinksResponse list(UUID itemId) {
        if (!items.existsById(itemId)) {
            throw new NotFoundException("Вещь не найдена");
        }
        List<ItemLink> own = links.findByItemId(itemId);
        List<ItemLink> reverse = links.findByLinkedItemId(itemId);

        Set<UUID> ids = new HashSet<>();
        own.forEach(l -> ids.add(l.getLinkedItemId()));
        reverse.forEach(l -> ids.add(l.getItemId()));
        Map<UUID, Item> byId = items.findAllById(ids).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity()));

        List<LinkResponse> accessories = new ArrayList<>();
        List<LinkResponse> parts = new ArrayList<>();
        for (ItemLink l : own) {
            Item other = byId.get(l.getLinkedItemId());
            if (other == null) continue;
            LinkResponse r = new LinkResponse(l.getId(), l.getLinkType(), ItemBrief.from(other));
            (l.getLinkType() == LinkType.BUNDLE_ACCESSORY ? accessories : parts).add(r);
        }
        List<LinkResponse> usedBy = new ArrayList<>();
        for (ItemLink l : reverse) {
            Item device = byId.get(l.getItemId());
            if (device != null) usedBy.add(new LinkResponse(l.getId(), l.getLinkType(), ItemBrief.from(device)));
        }
        return new ItemLinksResponse(accessories, parts, usedBy);
    }

    @Override
    public LinkResponse add(UUID itemId, LinkRequest request) {
        UUID otherId = request.linkedItemId();
        if (itemId.equals(otherId)) {
            throw new BadRequestException("Нельзя связать вещь саму с собой");
        }
        Item device = items.findById(itemId).orElseThrow(() -> new NotFoundException("Вещь не найдена"));
        Item other = items.findById(otherId).orElseThrow(() -> new NotFoundException("Связываемая вещь не найдена"));
        LinkType type = request.type();

        if (links.existsByItemIdAndLinkedItemIdAndLinkType(itemId, otherId, type)) {
            throw new ConflictException("Такая связь уже существует");
        }
        if (type == LinkType.BUNDLE_ACCESSORY) {
            if (device.getStatus().isOutOfService()) {
                throw new BadRequestException("Нельзя добавлять аксессуар к сломанному или списанному устройству");
            }
            if (links.existsByLinkedItemIdAndLinkType(otherId, LinkType.BUNDLE_ACCESSORY)) {
                throw new ConflictException("Этот аксессуар уже закреплён за другим устройством");
            }
            if (links.existsByItemIdAndLinkedItemIdAndLinkType(otherId, itemId, LinkType.BUNDLE_ACCESSORY)) {
                throw new BadRequestException("Это устройство уже является аксессуаром выбранной вещи");
            }
        }

        ItemLink link = new ItemLink();
        link.setItemId(itemId);
        link.setLinkedItemId(otherId);
        link.setLinkType(type);
        links.saveAndFlush(link);
        return new LinkResponse(link.getId(), type, ItemBrief.from(other));
    }

    @Override
    public void remove(UUID linkId) {
        ItemLink link = links.findById(linkId).orElseThrow(() -> new NotFoundException("Связь не найдена"));
        links.delete(link);
        links.flush();
    }
}
