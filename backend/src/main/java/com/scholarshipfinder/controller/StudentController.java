package com.scholarshipfinder.controller;

import com.scholarshipfinder.config.AppUser;
import com.scholarshipfinder.dto.EligibilityRequest;
import com.scholarshipfinder.dto.ScholarshipResponse;
import com.scholarshipfinder.entity.SavedScholarship;
import com.scholarshipfinder.entity.StudentProfile;
import com.scholarshipfinder.exception.ApiException;
import com.scholarshipfinder.repository.*;
import com.scholarshipfinder.service.AuditLogService;
import com.scholarshipfinder.service.EligibilityRules;
import com.scholarshipfinder.service.ScholarshipService;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Every method uses the logged-in user's id, so students only ever see their own data. */
@RestController
@RequestMapping("/api")
public class StudentController {
    private final ScholarshipService service;
    private final ScholarshipRepository scholarships;
    private final SavedScholarshipRepository saved;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final StudentProfileRepository profiles;
    private final Clock clock;
    private final AuditLogService audit;
    private final JdbcTemplate jdbc;

    public StudentController(ScholarshipService service, ScholarshipRepository scholarships,
                             SavedScholarshipRepository saved, UserRepository users,
                             NotificationRepository notifications, StudentProfileRepository profiles,
                             Clock clock, AuditLogService audit, JdbcTemplate jdbc) {
        this.service = service;
        this.scholarships = scholarships;
        this.saved = saved;
        this.users = users;
        this.notifications = notifications;
        this.profiles = profiles;
        this.clock = clock;
        this.audit = audit;
        this.jdbc = jdbc;
    }

    @PostMapping("/eligibility/check")
    public List<ScholarshipService.EligibilityResult> check(@Valid @RequestBody EligibilityRequest body,
                                                            @AuthenticationPrincipal AppUser user) {
        return service.checkEligibility(body, user.id());
    }

    @GetMapping("/saved")
    public List<ScholarshipResponse> list(@AuthenticationPrincipal AppUser user) {
        return service.toResponses(saved.findByUserIdOrderByIdDesc(user.id()).stream()
                .map(SavedScholarship::getScholarship).toList(), user.id());
    }

    @PostMapping("/saved/{scholarshipId}")
    public Map<String, String> save(@PathVariable Long scholarshipId, @AuthenticationPrincipal AppUser user) {
        if (saved.findByUserIdAndScholarshipId(user.id(), scholarshipId).isPresent()) {
            return Map.of("message", "Already saved");
        }
        SavedScholarship item = new SavedScholarship();
        item.setUser(users.getReferenceById(user.id()));
        item.setScholarship(scholarships.findById(scholarshipId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Scholarship not found")));
        saved.save(item);
        return Map.of("message", "Saved");
    }

    @DeleteMapping("/saved/{scholarshipId}")
    public Map<String, String> remove(@PathVariable Long scholarshipId, @AuthenticationPrincipal AppUser user) {
        saved.findByUserIdAndScholarshipId(user.id(), scholarshipId).ifPresent(saved::delete);
        return Map.of("message", "Removed");
    }

    @GetMapping("/deadlines")
    public List<ScholarshipResponse> deadlines(@AuthenticationPrincipal AppUser user) {
        return service.upcoming(user.id());
    }

    @GetMapping("/student/profile")
    public ResponseEntity<EligibilityRequest> getProfile(@AuthenticationPrincipal AppUser user) {
        return profiles.findByUserId(user.id())
                .map(p -> ResponseEntity.ok(toDto(p)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/student/profile")
    public EligibilityRequest saveProfile(@Valid @RequestBody EligibilityRequest body,
                                            @AuthenticationPrincipal AppUser user) {
        StudentProfile p = profiles.findByUserId(user.id()).orElseGet(() -> {
            StudentProfile created = new StudentProfile();
            created.setUser(users.getReferenceById(user.id()));
            return created;
        });
        p.setEducationLevel(body.educationLevel());
        p.setCourse(body.course());
        p.setYearOfStudy(body.yearOfStudy());
        p.setClass12Pct(body.class12Pct());
        p.setClass12Year(body.class12Year());
        p.setFamilyIncome(body.familyIncome());
        p.setGender(body.gender() == null || body.gender().isBlank() ? null : body.gender());
        p.setDomicileState(body.domicileState() == null || body.domicileState().isBlank() ? null : body.domicileState().trim());
        p.setIndianCitizen(body.indianCitizen());
        p.setRegularFulltime(body.regularFulltime());
        p.setUpdatedAt(LocalDateTime.now(clock));
        StudentProfile savedProfile = profiles.save(p);
        audit.log("student_profiles", savedProfile.getId(), "PROFILE", user.id(), "Updated profile (" + body.course() + ")");
        return toDto(savedProfile);
    }

    public record Dashboard(long totalScholarships, int savedCount, long closingSoon, long remindersSent,
                            boolean hasProfile, long matchingCount, List<ScholarshipResponse> upcomingSaved,
                            long awardsCount, java.math.BigDecimal totalAmountReceived,
                            List<Map<String, Object>> receivedAwards) { }

    @GetMapping("/student/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal AppUser user) {
        List<ScholarshipResponse> mine = list(user);
        List<ScholarshipResponse> upcoming = mine.stream()
                .filter(s -> s.daysLeft() != null && s.daysLeft() >= 0)
                .sorted(java.util.Comparator.comparing(ScholarshipResponse::daysLeft))
                .toList();
        long total = scholarships.count();
        var profile = profiles.findByUserId(user.id());
        long matching = profile.map(p -> service.checkEligibility(toDto(p), user.id()).stream()
                .filter(r -> r.status() == EligibilityRules.Status.ELIGIBLE).count()).orElse(0L);
        Map<String, Object> awardAgg = jdbc.queryForMap("""
            SELECT COUNT(*) AS cnt, COALESCE(SUM(amount_received), 0) AS total
            FROM scholarship_awards
            WHERE user_id = ?
            """, user.id());
        List<Map<String, Object>> receivedAwards = jdbc.queryForList("""
            SELECT s.name AS scholarshipName, sa.amount_received AS amountReceived, sa.received_date AS receivedDate
            FROM scholarship_awards sa
            INNER JOIN scholarships s ON s.id = sa.scholarship_id
            WHERE sa.user_id = ?
            ORDER BY sa.id DESC
            """, user.id());
        long awardsCount = ((Number) awardAgg.get("cnt")).longValue();
        java.math.BigDecimal totalReceived = (java.math.BigDecimal) awardAgg.get("total");
        return new Dashboard(total, mine.size(), upcoming.stream().filter(s -> s.daysLeft() <= 30).count(),
                notifications.countByUserIdAndStatus(user.id(), "SENT"), profile.isPresent(), matching, upcoming,
                awardsCount, totalReceived, receivedAwards);
    }

    private static EligibilityRequest toDto(StudentProfile p) {
        return new EligibilityRequest(p.getEducationLevel(), p.getCourse(), p.getYearOfStudy(),
                p.getClass12Pct(), p.getClass12Year(), p.getFamilyIncome(), p.getGender(),
                p.getDomicileState(), p.isIndianCitizen(), p.isRegularFulltime());
    }
}
