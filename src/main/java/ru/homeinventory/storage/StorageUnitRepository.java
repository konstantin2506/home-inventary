package ru.homeinventory.storage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StorageUnitRepository extends JpaRepository<StorageUnit, UUID> {

    List<StorageUnit> findByRoomIdOrderByNameAsc(UUID roomId);

    List<StorageUnit> findByRoomIdIn(Collection<UUID> roomIds);

    /** id самого места и всех вложенных в него (любой глубины). */
    @Query(nativeQuery = true, value = """
            with recursive sub as (
                select id from storage_units where id = :id
                union all
                select s.id from storage_units s join sub on s.parent_id = sub.id
            )
            select id from sub
            """)
    List<UUID> findSubtreeIds(@Param("id") UUID id);

    @Query(nativeQuery = true, value = """
            select storage_unit_id as "unitId", count(*) as "cnt"
            from items
            where room_id = :roomId and storage_unit_id is not null and status <> 'ARCHIVED'
            group by storage_unit_id
            """)
    List<ItemCount> countItemsByUnit(@Param("roomId") UUID roomId);

    @Query(nativeQuery = true, value = "select count(*) from items where storage_unit_id in (:ids)")
    long countItemsInUnits(@Param("ids") Collection<UUID> ids);

    @Query(nativeQuery = true, value = "select count(*) from items where power_unit_id in (:ids)")
    long countItemsPoweredByUnits(@Param("ids") Collection<UUID> ids);
}
