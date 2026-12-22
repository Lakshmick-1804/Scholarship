package com.scholarshipfinder.controller;

import com.scholarshipfinder.config.AppUser;
import com.scholarshipfinder.dto.ScholarshipRequest;
import com.scholarshipfinder.dto.ScholarshipResponse;
import com.scholarshipfinder.service.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Only ADMIN accounts reach these (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final ScholarshipService service;
    private final AnalyticsService analytics;
    private final ReminderService reminders;
    private final JdbcTemplate jdbc;

    public AdminController(ScholarshipService service, AnalyticsService analytics,
                           ReminderService reminders, JdbcTemplate jdbc) {
        this.service = service;
        this.analytics = analytics;
        this.reminders = reminders;
        this.jdbc = jdbc;
    }

    @GetMapping("/scholarships")
    public List<ScholarshipResponse> all() {
        return service.search(null, null, null, false, null);
    }

    @PostMapping("/scholarships")
    @ResponseStatus(HttpStatus.CREATED)
    public ScholarshipResponse create(@Valid @RequestBody ScholarshipRequest body,
                                      @AuthenticationPrincipal AppUser admin) {
        return service.create(body, admin.id());
    }

    @PutMapping("/scholarships/{id}")
    public ScholarshipResponse update(@PathVariable Long id, @Valid @RequestBody ScholarshipRequest body,
                                      @AuthenticationPrincipal AppUser admin) {
        return service.update(id, body, admin.id());
    }

    @DeleteMapping("/scholarships/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AppUser admin) {
        service.delete(id, admin.id());
    }

    @GetMapping("/analytics")
    public List<AnalyticsService.Report> analytics() {
        return analytics.run();
    }

    /** Runs the reminder job immediately, for demonstrations. */
    @PostMapping("/reminders/run")
    public ReminderService.Summary runReminders() {
        return reminders.sendDueReminders();
    }

    @GetMapping("/students")
    public List<Map<String, Object>> students() {
        return jdbc.queryForList("""
            SELECT id, full_name, email, role, created_at
            FROM users
            ORDER BY id DESC
            """);
    }

    @GetMapping("/audit-logs")
    public List<Map<String, Object>> auditLogs() {
        return jdbc.queryForList("""
            SELECT id, table_name, record_id, action, actor_user_id, old_values, new_values, changed_at
            FROM audit_logs
            ORDER BY id DESC
            LIMIT 50
            """);
    }
}
