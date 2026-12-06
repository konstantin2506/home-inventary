package ru.homeinventory.item;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 100)
    private String brand;

    @Column(length = 150)
    private String model;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Column(name = "room_id")
    private UUID roomId;

    @Column(name = "storage_unit_id")
    private UUID storageUnitId;

    @Column(name = "location_note", columnDefinition = "text")
    private String locationNote;

    @Column(name = "width_mm")
    private Integer widthMm;

    @Column(name = "height_mm")
    private Integer heightMm;

    @Column(name = "depth_mm")
    private Integer depthMm;

    @Column(name = "power_watts")
    private Integer powerWatts;

    @Column(name = "power_unit_id")
    private UUID powerUnitId;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Column(length = 200)
    private String store;

    @Column(name = "warranty_until")
    private LocalDate warrantyUntil;

    @Column(name = "product_url", columnDefinition = "text")
    private String productUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, String> specs = new LinkedHashMap<>();

    @Column(name = "detached_from_name", length = 200)
    private String detachedFromName;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public ItemCategory getCategory() { return category; }
    public void setCategory(ItemCategory category) { this.category = category; }

    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }

    public UUID getRoomId() { return roomId; }
    public void setRoomId(UUID roomId) { this.roomId = roomId; }

    public UUID getStorageUnitId() { return storageUnitId; }
    public void setStorageUnitId(UUID storageUnitId) { this.storageUnitId = storageUnitId; }

    public String getLocationNote() { return locationNote; }
    public void setLocationNote(String locationNote) { this.locationNote = locationNote; }

    public Integer getWidthMm() { return widthMm; }
    public void setWidthMm(Integer widthMm) { this.widthMm = widthMm; }

    public Integer getHeightMm() { return heightMm; }
    public void setHeightMm(Integer heightMm) { this.heightMm = heightMm; }

    public Integer getDepthMm() { return depthMm; }
    public void setDepthMm(Integer depthMm) { this.depthMm = depthMm; }

    public Integer getPowerWatts() { return powerWatts; }
    public void setPowerWatts(Integer powerWatts) { this.powerWatts = powerWatts; }

    public UUID getPowerUnitId() { return powerUnitId; }
    public void setPowerUnitId(UUID powerUnitId) { this.powerUnitId = powerUnitId; }

    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getStore() { return store; }
    public void setStore(String store) { this.store = store; }

    public LocalDate getWarrantyUntil() { return warrantyUntil; }
    public void setWarrantyUntil(LocalDate warrantyUntil) { this.warrantyUntil = warrantyUntil; }

    public String getProductUrl() { return productUrl; }
    public void setProductUrl(String productUrl) { this.productUrl = productUrl; }

    public Map<String, String> getSpecs() { return specs; }
    public void setSpecs(Map<String, String> specs) { this.specs = specs; }

    public String getDetachedFromName() { return detachedFromName; }
    public void setDetachedFromName(String detachedFromName) { this.detachedFromName = detachedFromName; }
}
