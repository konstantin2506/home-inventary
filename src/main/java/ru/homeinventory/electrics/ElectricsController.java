package ru.homeinventory.electrics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/rooms")
public class ElectricsController {

    private final ElectricsService service;

    public ElectricsController(ElectricsService service) {
        this.service = service;
    }

    @GetMapping("/{roomId}/electrics")
    public RoomElectrics electrics(@PathVariable UUID roomId) {
        return service.forRoom(roomId);
    }
}
