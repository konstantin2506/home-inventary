package ru.homeinventory.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PingController {

    private final JdbcTemplate jdbc;

    public PingController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Проверка, что приложение и БД живы. */
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Integer db = jdbc.queryForObject("select 1", Integer.class);
        return Map.of("status", "ok", "db", db != null && db == 1 ? "ok" : "fail");
    }
}
