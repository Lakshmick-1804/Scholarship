package com.scholarshipfinder.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Plain Java eligibility logic with no framework code, so it is easy to test and explain. */
public final class EligibilityRules {
    private EligibilityRules() { }

    public enum Status { ELIGIBLE, NOT_ELIGIBLE, CHECK_MANUALLY }

    public record Student(String level, String course, int year, BigDecimal class12Pct, int class12Year,
                          BigDecimal income, String gender, String state, boolean citizen, boolean fulltime) { }

    public record Criteria(String level, Set<String> courses, Integer minYear, Integer maxYear,
                           BigDecimal minPct, Integer minClass12Year, BigDecimal maxIncome, String gender,
                           String state, boolean needsCitizen, boolean needsFulltime, boolean complete) { }

    public record Result(Status status, List<String> reasons) { }

    public static Result check(Student s, Criteria c) {
        List<String> reasons = new ArrayList<>();
        if (!c.level().equalsIgnoreCase(s.level())) reasons.add("It is for " + c.level().toLowerCase() + " students");
        if (!c.courses().isEmpty() && c.courses().stream().noneMatch(x -> x.equalsIgnoreCase(s.course().trim())))
            reasons.add("Your course is not in the allowed list");
        if (c.minYear() != null && s.year() < c.minYear()) reasons.add("Year of study must be at least " + c.minYear());
        if (c.maxYear() != null && s.year() > c.maxYear()) reasons.add("Year of study must be at most " + c.maxYear());
        if (c.minPct() != null && s.class12Pct().compareTo(c.minPct()) < 0)
            reasons.add("Class 12 percentage is below " + c.minPct().stripTrailingZeros().toPlainString() + "%");
        if (c.minClass12Year() != null && s.class12Year() < c.minClass12Year())
            reasons.add("Class 12 must be passed in " + c.minClass12Year() + " or later");
        if (c.maxIncome() != null && s.income().compareTo(c.maxIncome()) > 0)
            reasons.add("Family income is above the limit");
        if (present(c.gender()) && !c.gender().equalsIgnoreCase(s.gender()))
            reasons.add("It is only for " + c.gender().toLowerCase() + " students");
        if (present(c.state()) && (s.state() == null || !c.state().trim().equalsIgnoreCase(s.state().trim())))
            reasons.add("Only for students from " + c.state());
        if (c.needsCitizen() && !s.citizen()) reasons.add("Indian citizenship is required");
        if (c.needsFulltime() && !s.fulltime()) reasons.add("A regular full-time course is required");

        if (!reasons.isEmpty()) return new Result(Status.NOT_ELIGIBLE, reasons);
        if (!c.complete())
            return new Result(Status.CHECK_MANUALLY, List.of("Some official criteria cannot be checked by this form"));
        return new Result(Status.ELIGIBLE, reasons);
    }

    private static boolean present(String text) {
        return text != null && !text.isBlank();
    }
}
