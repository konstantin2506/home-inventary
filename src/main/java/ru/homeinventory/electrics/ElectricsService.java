package ru.homeinventory.electrics;

import java.util.UUID;

public interface ElectricsService {

    /** Раздел «Электрика» комнаты: нагрузка комнаты и узлов, освещение, потребители, запасные лампы. */
    RoomElectrics forRoom(UUID roomId);
}
