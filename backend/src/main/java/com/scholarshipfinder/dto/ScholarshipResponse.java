package com.scholarshipfinder.dto;

import com.scholarshipfinder.entity.Scholarship;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public record ScholarshipResponse(
        Long id, String name, String provider, String description, BigDecimal amount, String amountNote,
        String educationLevel, Integer minYear, Integer maxYear, BigDecimal minClass12Pct,
        Integer minClass12Year, BigDecimal maxFamilyIncome, String gender, String domicileState,
        boolean requiresIndianCitizen, boolean requiresRegularFulltime, String otherCriteria,
        boolean criteriaComplete, LocalDate deadline, String applicationUrl, String sourceUrl,
        LocalDate verifiedOn, Set<String> courses, String summary, Long daysLeft, boolean saved) {

    public static ScholarshipResponse of(Scholarship s, LocalDate today, boolean saved) {
        Long daysLeft = s.getDeadline() == null ? null : ChronoUnit.DAYS.between(today, s.getDeadline());
        return new ScholarshipResponse(s.getId(), s.getName(), s.getProvider(), s.getDescription(),
                s.getAmount(), s.getAmountNote(), s.getEducationLevel(), s.getMinYear(), s.getMaxYear(),
                s.getMinClass12Pct(), s.getMinClass12Year(), s.getMaxFamilyIncome(), s.getGender(),
                s.getDomicileState(), s.isRequiresIndianCitizen(), s.isRequiresRegularFulltime(),
                s.getOtherCriteria(), s.isCriteriaComplete(), s.getDeadline(), s.getApplicationUrl(),
                s.getSourceUrl(), s.getVerifiedOn(), new TreeSet<>(s.getCourses()), summary(s), daysLeft, saved);
    }

    private static String summary(Scholarship s) {
        List<String> parts = new ArrayList<>();
        parts.add(s.getEducationLevel().charAt(0) + s.getEducationLevel().substring(1).toLowerCase());
        if (s.getMinYear() != null && s.getMinYear().equals(s.getMaxYear())) parts.add("year " + s.getMinYear());
        parts.add(s.getCourses().isEmpty() ? "any course" : String.join(", ", new TreeSet<>(s.getCourses())));
        if (s.getMinClass12Pct() != null) {
            parts.add("Class 12 at least " + s.getMinClass12Pct().stripTrailingZeros().toPlainString() + "%");
        }
        if (s.getMaxFamilyIncome() != null) {
            parts.add("family income up to Rs " + s.getMaxFamilyIncome().setScale(0, RoundingMode.DOWN).toPlainString());
        }
        return String.join(" · ", parts);
    }
}
