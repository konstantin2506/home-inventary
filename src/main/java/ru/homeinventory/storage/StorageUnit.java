package ru.homeinventory.storage;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "storage_units")
public class StorageUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "room_id", nullable = false, updatable = false)
    private UUID roomId;

    @Column(name = "parent_id")
    private UUID parentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StorageType type;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "text")
    private String note;

    @Column(name = "max_power_watts")
    private Integer maxPowerWatts;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRoomId() { return roomId; }
    public void setRoomId(UUID roomId) { this.roomId = roomId; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
    public StorageType getType() { return type; }
    public void setType(StorageType type) { this.type = type; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Integer getMaxPowerWatts() { return maxPowerWatts; }
    public void setMaxPowerWatts(Integer maxPowerWatts) { this.maxPowerWatts = maxPowerWatts; }
}
