package com.scholarshipfinder.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Runs the queries written in database/analytics_queries.sql against live MySQL data. */
@Service
public class AnalyticsService {
    private record Query(String key, String title, String concepts, String sql) { }

    public record Report(String key, String title, String concepts, String sql, List<Map<String, Object>> rows) { }

    private final JdbcTemplate jdbc;
    private final List<Query> queries;

    public AnalyticsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.queries = load();
    }

    public List<Report> run() {
        return queries.stream()
                .map(q -> new Report(q.key(), q.title(), q.concepts(), q.sql(), jdbc.queryForList(q.sql())))
                .toList();
    }

    private static List<Query> load() {
        try {
            String file = new ClassPathResource("analytics_queries.sql")
                    .getContentAsString(StandardCharsets.UTF_8);
            List<Query> list = new ArrayList<>();
            String[] blocks = file.split("-- @query ");
            for (int i = 1; i < blocks.length; i++) {
                String[] lines = blocks[i].split("\\R", 2);
                String[] head = lines[0].split("\\|");
                String sql = lines[1].substring(0, lines[1].indexOf(';')).trim();
                list.add(new Query(head[0].trim(), head[1].trim(), head[2].trim(), sql));
            }
            return list;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
