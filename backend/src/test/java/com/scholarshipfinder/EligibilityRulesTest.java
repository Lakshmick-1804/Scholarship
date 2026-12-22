package com.scholarshipfinder;

import static com.scholarshipfinder.service.EligibilityRules.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EligibilityRulesTest {
    private static Student student(String course, String pct, String income) {
        return new Student("UNDERGRADUATE", course, 1, new BigDecimal(pct), 2026,
                new BigDecimal(income), "FEMALE", "Karnataka", true, true);
    }

    private static Criteria criteria(Set<String> courses, boolean complete) {
        return new Criteria("UNDERGRADUATE", courses, 1, 1, new BigDecimal("60"), null,
                new BigDecimal("1500000"), null, null, true, true, complete);
    }

    @Test
    void exactLimitsAreEligible() {
        assertEquals(Status.ELIGIBLE, check(student("B.Sc", "60", "1500000"), criteria(Set.of(), true)).status());
    }

    @Test
    void everyFailedRuleIsReported() {
        assertEquals(2, check(student("B.Sc", "59.99", "1500001"), criteria(Set.of(), true)).reasons().size());
    }

    @Test
    void wrongCourseIsNotEligible() {
        assertEquals(Status.NOT_ELIGIBLE,
                check(student("B.Com", "90", "1000"), criteria(Set.of("MBBS"), true)).status());
    }

    @Test
    void incompleteCriteriaNeverSayEligible() {
        assertEquals(Status.CHECK_MANUALLY,
                check(student("MBBS", "90", "1000"), criteria(Set.of("MBBS"), false)).status());
    }
}
