package ru.homeinventory.link;

import jakarta.persistence.*;

import java.util.UUID;

/** itemId — основное устройство, linkedItemId — аксессуар или расходник. */
@Entity
@Table(name = "item_links")
public class ItemLink {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "item_id", nullable = false, updatable = false)
    private UUID itemId;

    @Column(name = "linked_item_id", nullable = false, updatable = false)
    private UUID linkedItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "link_type", nullable = false, length = 20, updatable = false)
    private LinkType linkType;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getItemId() { return itemId; }
    public void setItemId(UUID itemId) { this.itemId = itemId; }
    public UUID getLinkedItemId() { return linkedItemId; }
    public void setLinkedItemId(UUID linkedItemId) { this.linkedItemId = linkedItemId; }
    public LinkType getLinkType() { return linkType; }
    public void setLinkType(LinkType linkType) { this.linkType = linkType; }
}
