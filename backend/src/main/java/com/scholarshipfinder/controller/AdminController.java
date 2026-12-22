package com.scholarshipfinder.controller;

import com.scholarshipfinder.config.AppUser;
import com.scholarshipfinder.dto.ScholarshipRequest;
import com.scholarshipfinder.dto.ScholarshipResponse;
import com.scholarshipfinder.entity.ScholarshipAward;
import com.scholarshipfinder.exception.ApiException;
import com.scholarshipfinder.repository.*;
import com.scholarshipfinder.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final ScholarshipAwardRepository awards;
    private final UserRepository users;
    private final ScholarshipRepository scholarships;
    private final AuditLogService audit;

    public AdminController(ScholarshipService service, AnalyticsService analytics,
                           ReminderService reminders, JdbcTemplate jdbc,
                           ScholarshipAwardRepository awards, UserRepository users,
                           ScholarshipRepository scholarships, AuditLogService audit) {
        this.service = service;
        this.analytics = analytics;
        this.reminders = reminders;
        this.jdbc = jdbc;
        this.awards = awards;
        this.users = users;
        this.scholarships = scholarships;
        this.audit = audit;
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

    /** Sends a TEST/DEMO reminder to students who saved a specific scholarship. */
    @PostMapping("/reminders/test/{scholarshipId}")
    public ReminderService.TestSummary testReminder(@PathVariable Long scholarshipId) {
        return reminders.sendTestReminder(scholarshipId);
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

    public record AwardRequest(@NotNull Long scholarshipId, @NotNull @DecimalMin("0") BigDecimal amountReceived,
                               LocalDate receivedDate) { }

    public record AwardUpdateRequest(@NotNull @DecimalMin("0") BigDecimal amountReceived, LocalDate receivedDate) { }

    public record AwardResponse(Long id, Long userId, Long scholarshipId, String scholarshipName,
                                BigDecimal amountReceived, LocalDate receivedDate, LocalDateTime recordedAt) { }

    @GetMapping("/students/{userId}/awards")
    public List<AwardResponse> studentAwards(@PathVariable Long userId) {
        return awards.findByUserIdOrderByIdDesc(userId).stream()
                .map(a -> new AwardResponse(a.getId(), a.getUser().getId(), a.getScholarship().getId(),
                        a.getScholarship().getName(), a.getAmountReceived(), a.getReceivedDate(), a.getRecordedAt()))
                .toList();
    }

    @PostMapping("/students/{userId}/awards")
    @ResponseStatus(HttpStatus.CREATED)
    public AwardResponse addAward(@PathVariable Long userId, @Valid @RequestBody AwardRequest body,
                                  @AuthenticationPrincipal AppUser admin) {
        if (awards.existsByUserIdAndScholarshipId(userId, body.scholarshipId())) {
            throw new ApiException(HttpStatus.CONFLICT, "This student already has an award for that scholarship");
        }
        var user = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        var s = scholarships.findById(body.scholarshipId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Scholarship not found"));
        ScholarshipAward a = new ScholarshipAward();
        a.setUser(user);
        a.setScholarship(s);
        a.setAmountReceived(body.amountReceived());
        a.setReceivedDate(body.receivedDate());
        a.setRecordedAt(LocalDateTime.now());
        ScholarshipAward saved = awards.save(a);
        audit.log("scholarship_awards", saved.getId(), "AWARD_ADD", admin.id(),
                "Awarded Rs " + body.amountReceived() + " (" + s.getName() + ") to user #" + userId);
        return new AwardResponse(saved.getId(), userId, s.getId(), s.getName(),
                saved.getAmountReceived(), saved.getReceivedDate(), saved.getRecordedAt());
    }

    @PutMapping("/awards/{awardId}")
    public AwardResponse updateAward(@PathVariable Long awardId, @Valid @RequestBody AwardUpdateRequest body,
                                     @AuthenticationPrincipal AppUser admin) {
        ScholarshipAward a = awards.findById(awardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Award not found"));
        a.setAmountReceived(body.amountReceived());
        a.setReceivedDate(body.receivedDate());
        ScholarshipAward saved = awards.save(a);
        audit.log("scholarship_awards", saved.getId(), "AWARD_EDIT", admin.id(),
                "Updated award #" + awardId + " to Rs " + body.amountReceived());
        return new AwardResponse(saved.getId(), saved.getUser().getId(), saved.getScholarship().getId(),
                saved.getScholarship().getName(), saved.getAmountReceived(), saved.getReceivedDate(), saved.getRecordedAt());
    }

    @DeleteMapping("/awards/{awardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAward(@PathVariable Long awardId, @AuthenticationPrincipal AppUser admin) {
        ScholarshipAward a = awards.findById(awardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Award not found"));
        awards.delete(a);
        audit.log("scholarship_awards", awardId, "AWARD_DELETE", admin.id(),
                "Removed award #" + awardId + " for user #" + a.getUser().getId());
    }
}
