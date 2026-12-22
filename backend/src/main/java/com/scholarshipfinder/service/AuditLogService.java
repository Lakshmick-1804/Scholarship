package com.scholarshipfinder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Application-level audit logger for auth and profile events (never logs passwords or tokens). */
@Service
public class AuditLogService {
    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);
    private final JdbcTemplate jdbc;

    public AuditLogService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void log(String tableName, Long recordId, String action, Long actorUserId, String detail) {
        try {
            jdbc.update(
                "INSERT INTO audit_logs (table_name, record_id, action, actor_user_id, new_values) VALUES (?, ?, ?, ?, JSON_OBJECT('detail', ?))",
                tableName, recordId, action, actorUserId, detail
            );
        } catch (Exception e) {
            log.warn("Could not write audit log ({} {}): {}", action, tableName, e.getMessage());
        }
    }
}
