package ru.homeinventory.room;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoomRepository extends JpaRepository<Room, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @Query(nativeQuery = true, value = """
            select r.id as "id", r.name as "name", r.room_max_power_watts as "roomMaxPowerWatts",
                   (select count(*) from storage_units s where s.room_id = r.id) as "storageUnitCount",
                   (select count(*) from items i where i.room_id = r.id and i.status <> 'ARCHIVED') as "itemCount"
            from rooms r
            order by lower(r.name)
            """)
    List<RoomSummary> findAllSummaries();

    @Query(nativeQuery = true, value = """
            select r.id as "id", r.name as "name", r.room_max_power_watts as "roomMaxPowerWatts",
                   (select count(*) from storage_units s where s.room_id = r.id) as "storageUnitCount",
                   (select count(*) from items i where i.room_id = r.id and i.status <> 'ARCHIVED') as "itemCount"
            from rooms r
            where r.id = :id
            """)
    Optional<RoomSummary> findSummaryById(@Param("id") UUID id);

    @Query(nativeQuery = true, value = "select count(*) from storage_units where room_id = :id")
    long countStorageUnits(@Param("id") UUID id);

    @Query(nativeQuery = true, value = "select count(*) from items where room_id = :id")
    long countItems(@Param("id") UUID id);

    @Query(nativeQuery = true, value = """
            select count(*) from items i
            join storage_units s on s.id = i.power_unit_id
            where s.room_id = :id
            """)
    long countPoweredItems(@Param("id") UUID id);
}
