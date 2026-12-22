package com.scholarshipfinder.service;

import com.scholarshipfinder.dto.*;
import com.scholarshipfinder.entity.Scholarship;
import com.scholarshipfinder.exception.ApiException;
import com.scholarshipfinder.repository.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScholarshipService {
    private final ScholarshipRepository scholarships;
    private final SavedScholarshipRepository saved;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public ScholarshipService(ScholarshipRepository scholarships, SavedScholarshipRepository saved,
                              JdbcTemplate jdbc, Clock clock) {
        this.scholarships = scholarships;
        this.saved = saved;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public List<ScholarshipResponse> search(String q, String level, String course, boolean openOnly, Long userId) {
        return search(q, level, course, openOnly, null, null, userId);
    }

    public List<ScholarshipResponse> search(String q, String level, String course, boolean openOnly,
                                            BigDecimal maxIncome, String sort, Long userId) {
        String like = blankToNull(q) == null ? null : "%" + q.trim().toLowerCase() + "%";
        List<Scholarship> rows = new ArrayList<>(scholarships.search(like, blankToNull(level),
                blankToNull(course), openOnly, maxIncome, LocalDate.now(clock)));
        if ("amount_desc".equals(sort)) {
            rows.sort(Comparator.comparing(Scholarship::getAmount, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Scholarship::getName));
        } else if ("amount_asc".equals(sort)) {
            rows.sort(Comparator.comparing(Scholarship::getAmount, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Scholarship::getName));
        }
        return toResponses(rows, userId);
    }

    public Map<String, Object> publicStats() {
        return jdbc.queryForMap("""
            SELECT COUNT(*) AS totalScholarships,
                   SUM(CASE WHEN deadline IS NULL OR deadline >= ? THEN 1 ELSE 0 END) AS openScholarships,
                   COUNT(DISTINCT provider) AS totalProviders
            FROM scholarships
            """, LocalDate.now(clock));
    }

    public List<ScholarshipResponse> upcoming(Long userId) {
        return toResponses(scholarships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now(clock)), userId);
    }

    public ScholarshipResponse get(Long id, Long userId) {
        return toResponses(List.of(find(id)), userId).get(0);
    }

    public List<ScholarshipResponse> toResponses(List<Scholarship> list, Long userId) {
        Set<Long> savedIds = userId == null ? Set.of() : saved.findByUserIdOrderByIdDesc(userId).stream()
                .map(x -> x.getScholarship().getId()).collect(Collectors.toSet());
        LocalDate today = LocalDate.now(clock);
        return list.stream().map(s -> ScholarshipResponse.of(s, today, savedIds.contains(s.getId()))).toList();
    }

    public record EligibilityResult(ScholarshipResponse scholarship, EligibilityRules.Status status,
                                    List<String> reasons) { }

    public List<EligibilityResult> checkEligibility(EligibilityRequest r, Long userId) {
        EligibilityRules.Student student = new EligibilityRules.Student(r.educationLevel(), r.course(),
                r.yearOfStudy(), r.class12Pct(), r.class12Year(), r.familyIncome(), r.gender(),
                r.domicileState(), r.indianCitizen(), r.regularFulltime());
        return search(null, null, null, false, userId).stream().map(s -> {
            EligibilityRules.Result result = EligibilityRules.check(student, new EligibilityRules.Criteria(
                    s.educationLevel(), s.courses(), s.minYear(), s.maxYear(), s.minClass12Pct(),
                    s.minClass12Year(), s.maxFamilyIncome(), s.gender(), s.domicileState(),
                    s.requiresIndianCitizen(), s.requiresRegularFulltime(), s.criteriaComplete()));
            return new EligibilityResult(s, result.status(), result.reasons());
        }).toList();
    }

    @Transactional
    public ScholarshipResponse create(ScholarshipRequest r, Long adminId) {
        if (scholarships.existsByNameAndProvider(r.name().trim(), r.provider().trim())) throw duplicate();
        return withActor(adminId, () -> save(new Scholarship(), r));
    }

    @Transactional
    public ScholarshipResponse update(Long id, ScholarshipRequest r, Long adminId) {
        Scholarship s = find(id);
        if (scholarships.existsByNameAndProviderAndIdNot(r.name().trim(), r.provider().trim(), id)) throw duplicate();
        return withActor(adminId, () -> save(s, r));
    }

    @Transactional
    public void delete(Long id, Long adminId) {
        Scholarship s = find(id);
        withActor(adminId, () -> {
            scholarships.delete(s);
            scholarships.flush();
            return null;
        });
    }

    private ScholarshipResponse save(Scholarship s, ScholarshipRequest r) {
        if (r.minYear() != null && r.maxYear() != null && r.minYear() > r.maxYear()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum year is after maximum year",
                    Map.of("maxYear", "Must not be less than the minimum year"));
        }
        s.setName(r.name().trim());
        s.setProvider(r.provider().trim());
        s.setDescription(r.description().trim());
        s.setAmount(r.amount());
        s.setAmountNote(blankToNull(r.amountNote()));
        s.setEducationLevel(r.educationLevel());
        s.setMinYear(r.minYear());
        s.setMaxYear(r.maxYear());
        s.setMinClass12Pct(r.minClass12Pct());
        s.setMinClass12Year(r.minClass12Year());
        s.setMaxFamilyIncome(r.maxFamilyIncome());
        s.setGender(blankToNull(r.gender()));
        s.setDomicileState(blankToNull(r.domicileState()));
        s.setRequiresIndianCitizen(r.requiresIndianCitizen());
        s.setRequiresRegularFulltime(r.requiresRegularFulltime());
        s.setOtherCriteria(blankToNull(r.otherCriteria()));
        s.setCriteriaComplete(r.criteriaComplete());
        s.setDeadline(r.deadline());
        s.setApplicationUrl(r.applicationUrl().trim());
        s.setSourceUrl(blankToNull(r.sourceUrl()));
        s.setVerifiedOn(r.verifiedOn());
        s.setUpdatedAt(LocalDateTime.now(clock));
        s.getCourses().clear();
        if (r.courses() != null) s.getCourses().addAll(r.courses());
        return ScholarshipResponse.of(scholarships.saveAndFlush(s), LocalDate.now(clock), false);
    }

    /** Tells the audit triggers who is making the change (same connection, same transaction). */
    private <T> T withActor(Long adminId, java.util.function.Supplier<T> work) {
        jdbc.update("SET @actor_user_id = ?", adminId);
        try {
            return work.get();
        } finally {
            jdbc.execute("SET @actor_user_id = NULL");
        }
    }

    private Scholarship find(Long id) {
        return scholarships.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Scholarship not found"));
    }

    private static ApiException duplicate() {
        return new ApiException(HttpStatus.CONFLICT, "This provider already has a scholarship with that name");
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
