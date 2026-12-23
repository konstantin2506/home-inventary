package ru.homeinventory.backup;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.BadRequestException;

@Service
public class BackupServiceImpl implements BackupService {

    private final JdbcTemplate jdbc;

    public BackupServiceImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public String export() {
        // места идут от корней к вложенным, чтобы при восстановлении родитель уже существовал
        return jdbc.queryForObject("""
                with recursive tree(id, depth) as (
                    select id, 0 from storage_units where parent_id is null
                    union all
                    select s.id, t.depth + 1 from storage_units s join tree t on s.parent_id = t.id
                )
                select jsonb_build_object(
                    'version', 1,
                    'rooms', coalesce((select jsonb_agg(to_jsonb(r)) from rooms r), '[]'),
                    'storage_units', coalesce((select jsonb_agg(to_jsonb(s) order by t.depth)
                                               from storage_units s join tree t on t.id = s.id), '[]'),
                    'items', coalesce((select jsonb_agg(to_jsonb(i)) from items i), '[]'),
                    'item_links', coalesce((select jsonb_agg(to_jsonb(l)) from item_links l), '[]')
                )::text
                """, String.class);
    }

    @Override
    @Transactional
    public void restore(String json) {
        Boolean valid = jdbc.queryForObject("""
                select coalesce(d->>'version' = '1'
                    and jsonb_typeof(d->'rooms') = 'array' and jsonb_typeof(d->'storage_units') = 'array'
                    and jsonb_typeof(d->'items') = 'array' and jsonb_typeof(d->'item_links') = 'array', false)
                from (select cast(? as jsonb) as d) x
                """, Boolean.class, json);
        if (!Boolean.TRUE.equals(valid)) {
            throw new BadRequestException("Это не файл резервной копии");
        }
        jdbc.execute("delete from item_links; delete from items; delete from storage_units; delete from rooms");
        for (String table : new String[]{"rooms", "storage_units", "items", "item_links"}) {
            jdbc.update("insert into " + table + " select * from jsonb_populate_recordset(null::" + table
                    + ", cast(? as jsonb) -> '" + table + "')", json);
        }
    }
}
