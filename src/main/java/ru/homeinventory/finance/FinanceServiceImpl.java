package ru.homeinventory.finance;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FinanceServiceImpl implements FinanceService {

    private static final String NOT_ARCHIVED = "i.status <> 'ARCHIVED'";

    private static final RowMapper<FinanceSlice> SLICE = (rs, n) ->
            new FinanceSlice(rs.getString("label"), rs.getBigDecimal("total"), rs.getLong("cnt"));

    private final JdbcTemplate jdbc;

    public FinanceServiceImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public FinanceSummary summary() {
        return jdbc.query("select coalesce(sum(i.price), 0) as total, count(*) as cnt, count(i.price) as priced "
                        + "from items i where " + NOT_ARCHIVED, rs -> {
            rs.next();
            BigDecimal total = rs.getBigDecimal("total");
            long count = rs.getLong("cnt");
            long priced = rs.getLong("priced");
            return new FinanceSummary(total, count, priced, byRoom(), byCategory(), byYear());
        });
    }

    private List<FinanceSlice> byRoom() {
        return jdbc.query("select coalesce(r.name, 'Без комнаты') as label, coalesce(sum(i.price), 0) as total, count(*) as cnt "
                + "from items i left join rooms r on r.id = i.room_id where " + NOT_ARCHIVED
                + " group by r.id, r.name order by total desc, label", SLICE);
    }

    private List<FinanceSlice> byCategory() {
        return jdbc.query("select i.category as label, coalesce(sum(i.price), 0) as total, count(*) as cnt "
                + "from items i where " + NOT_ARCHIVED + " group by i.category order by total desc, label", SLICE);
    }

    private List<FinanceSlice> byYear() {
        return jdbc.query("select coalesce(extract(year from i.purchase_date)::int::text, 'Без даты') as label, "
                + "coalesce(sum(i.price), 0) as total, count(*) as cnt "
                + "from items i where " + NOT_ARCHIVED
                + " group by extract(year from i.purchase_date) "
                + "order by extract(year from i.purchase_date) desc nulls last", SLICE);
    }
}
