package ru.homeinventory.search;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.item.ItemService;
import ru.homeinventory.room.Room;
import ru.homeinventory.room.RoomRepository;
import ru.homeinventory.storage.StorageUnit;
import ru.homeinventory.storage.StorageUnitRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SearchServiceImpl implements SearchService {

    private static final int MAX_ITEMS = 100;
    private static final int MAX_PLACES = 50;

    /** Полный путь каждого места: названия предков и самого места через пробел. */
    private static final String PATHS_CTE = """
            with recursive up(id, path) as (
                select id, name::text from storage_units where parent_id is null
                union all
                select s.id, up.path || ' ' || s.name from storage_units s join up on s.parent_id = up.id
            )
            """;

    private static final String ITEMS_SQL = PATHS_CTE + """
            select x.id from (
                select i.id as id, i.name as name, i.status as status,
                       concat_ws(' ', i.name, i.brand, i.model, i.location_note, i.store, i.product_url,
                                 r.name, up.path, sp.t) as hay
                from items i
                left join rooms r on r.id = i.room_id
                left join up on up.id = i.storage_unit_id
                left join lateral (
                    select coalesce(string_agg(e.k || ': ' || e.v, ' '), '') as t from jsonb_each_text(i.specs) e(k, v)
                ) sp on true
            ) x
            where (:archived or x.status <> 'ARCHIVED') and (%s)
            order by lower(x.name)
            limit %d
            """;

    private static final String PLACES_SQL = PATHS_CTE + """
            select x.id from (
                select s.id as id, s.name as name,
                       concat_ws(' ', up.path, s.note, r.name) as hay
                from storage_units s
                join rooms r on r.id = s.room_id
                join up on up.id = s.id
            ) x
            where %s
            order by lower(x.name)
            limit %d
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final ItemService itemService;
    private final StorageUnitRepository units;
    private final RoomRepository rooms;

    public SearchServiceImpl(NamedParameterJdbcTemplate jdbc, ItemService itemService,
                             StorageUnitRepository units, RoomRepository rooms) {
        this.jdbc = jdbc;
        this.itemService = itemService;
        this.units = units;
        this.rooms = rooms;
    }

    @Override
    public SearchResult search(String rawQuery, boolean includeArchived) {
        SearchQuery q = SearchQuery.parse(rawQuery);
        if (q.isEmpty()) {
            return new SearchResult("", List.of(), List.of());
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("phrase", q.phrase())
                .addValue("archived", includeArchived);
        String match = matchClause(q, params);

        List<UUID> itemIds = jdbc.query(ITEMS_SQL.formatted(match, MAX_ITEMS), params, (rs, n) -> rs.getObject("id", UUID.class));
        List<UUID> placeIds = jdbc.query(PLACES_SQL.formatted(match, MAX_PLACES), params, (rs, n) -> rs.getObject("id", UUID.class));

        return new SearchResult(rawQuery.strip(), itemService.getAll(itemIds), toHits(placeIds));
    }

    /** (hay LIKE фраза) OR (hay LIKE слово1 AND hay LIKE слово2 ...). */
    private static String matchClause(SearchQuery q, MapSqlParameterSource params) {
        StringBuilder sb = new StringBuilder("x.hay ilike :phrase");
        if (q.tokens().size() > 1) {
            sb.append(" or (");
            for (int i = 0; i < q.tokens().size(); i++) {
                params.addValue("t" + i, q.tokens().get(i));
                sb.append(i == 0 ? "" : " and ").append("x.hay ilike :t").append(i);
            }
            sb.append(")");
        }
        return sb.toString();
    }

    private List<StorageHit> toHits(List<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<StorageUnit> found = units.findAllById(ids);
        Set<UUID> roomIds = found.stream().map(StorageUnit::getRoomId).collect(Collectors.toSet());
        Map<UUID, String> roomNames = rooms.findAllById(roomIds).stream()
                .collect(Collectors.toMap(Room::getId, Room::getName));
        Map<UUID, StorageUnit> all = units.findByRoomIdIn(roomIds).stream()
                .collect(Collectors.toMap(StorageUnit::getId, u -> u));

        Map<UUID, StorageUnit> byId = found.stream().collect(Collectors.toMap(StorageUnit::getId, u -> u));
        List<StorageHit> hits = new ArrayList<>();
        for (UUID id : ids) {                       // сохраняем порядок выдачи SQL
            StorageUnit u = byId.get(id);
            if (u != null) {
                hits.add(new StorageHit(u.getId(), u.getRoomId(), roomNames.get(u.getRoomId()), u.getName(),
                        u.getType(), path(u.getId(), all), u.getNote()));
            }
        }
        return hits;
    }

    private static String path(UUID unitId, Map<UUID, StorageUnit> map) {
        Deque<String> parts = new ArrayDeque<>();
        UUID cur = unitId;
        for (int guard = 0; cur != null && guard < 50; guard++) {
            StorageUnit u = map.get(cur);
            if (u == null) break;
            parts.addFirst(u.getName());
            cur = u.getParentId();
        }
        return String.join(" › ", parts);
    }
}
