package ru.homeinventory.room;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "room_max_power_watts")
    private Integer roomMaxPowerWatts;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getRoomMaxPowerWatts() { return roomMaxPowerWatts; }
    public void setRoomMaxPowerWatts(Integer roomMaxPowerWatts) { this.roomMaxPowerWatts = roomMaxPowerWatts; }
}
