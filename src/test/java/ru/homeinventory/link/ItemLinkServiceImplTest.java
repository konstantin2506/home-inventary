package ru.homeinventory.link;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.common.ConflictException;
import ru.homeinventory.item.Item;
import ru.homeinventory.item.ItemCategory;
import ru.homeinventory.item.ItemRepository;
import ru.homeinventory.item.ItemStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemLinkServiceImplTest {

    @Mock ItemLinkRepository links;
    @Mock ItemRepository items;
    @InjectMocks ItemLinkServiceImpl service;

    private static Item item(ItemStatus status) {
        Item i = new Item();
        i.setId(UUID.randomUUID());
        i.setName("x");
        i.setCategory(ItemCategory.OTHER);
        i.setStatus(status);
        return i;
    }

    @Test
    void rejectsLinkToSelf() {
        UUID id = UUID.randomUUID();
        assertThrows(BadRequestException.class,
                () -> service.add(id, new LinkRequest(id, LinkType.COMPATIBLE_PART)));
    }

    @Test
    void rejectsDuplicatePair() {
        Item a = item(ItemStatus.ACTIVE), b = item(ItemStatus.SPARE);
        when(items.findById(a.getId())).thenReturn(Optional.of(a));
        when(items.findById(b.getId())).thenReturn(Optional.of(b));
        when(links.existsByItemIdAndLinkedItemIdAndLinkType(a.getId(), b.getId(), LinkType.COMPATIBLE_PART))
                .thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.add(a.getId(), new LinkRequest(b.getId(), LinkType.COMPATIBLE_PART)));
    }

    @Test
    void accessoryCannotBelongToTwoDevices() {
        Item device = item(ItemStatus.ACTIVE), acc = item(ItemStatus.ACTIVE);
        when(items.findById(device.getId())).thenReturn(Optional.of(device));
        when(items.findById(acc.getId())).thenReturn(Optional.of(acc));
        when(links.existsByLinkedItemIdAndLinkType(acc.getId(), LinkType.BUNDLE_ACCESSORY)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.add(device.getId(), new LinkRequest(acc.getId(), LinkType.BUNDLE_ACCESSORY)));
    }

    @Test
    void cannotAttachAccessoryToBrokenDevice() {
        Item device = item(ItemStatus.BROKEN), acc = item(ItemStatus.ACTIVE);
        when(items.findById(device.getId())).thenReturn(Optional.of(device));
        when(items.findById(acc.getId())).thenReturn(Optional.of(acc));

        assertThrows(BadRequestException.class,
                () -> service.add(device.getId(), new LinkRequest(acc.getId(), LinkType.BUNDLE_ACCESSORY)));
    }

    @Test
    void cannotCreateReverseBundleLink() {
        Item device = item(ItemStatus.ACTIVE), other = item(ItemStatus.ACTIVE);
        when(items.findById(device.getId())).thenReturn(Optional.of(device));
        when(items.findById(other.getId())).thenReturn(Optional.of(other));
        when(links.existsByItemIdAndLinkedItemIdAndLinkType(other.getId(), device.getId(), LinkType.BUNDLE_ACCESSORY))
                .thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> service.add(device.getId(), new LinkRequest(other.getId(), LinkType.BUNDLE_ACCESSORY)));
    }

    @Test
    void addsValidLink() {
        Item device = item(ItemStatus.ACTIVE), part = item(ItemStatus.SPARE);
        when(items.findById(device.getId())).thenReturn(Optional.of(device));
        when(items.findById(part.getId())).thenReturn(Optional.of(part));
        when(links.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        LinkResponse res = service.add(device.getId(), new LinkRequest(part.getId(), LinkType.COMPATIBLE_PART));

        assertEquals(LinkType.COMPATIBLE_PART, res.type());
        assertEquals(part.getId(), res.item().id());
    }
}
