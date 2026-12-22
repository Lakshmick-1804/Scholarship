package com.scholarshipfinder.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/** What the admin form sends when adding or editing a scholarship. */
public record ScholarshipRequest(
        @NotBlank(message = "Name is required") @Size(max = 150) String name,
        @NotBlank(message = "Provider is required") @Size(max = 150) String provider,
        @NotBlank(message = "Description is required") @Size(max = 2000) String description,
        @PositiveOrZero(message = "Amount cannot be negative") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @Size(max = 255) String amountNote,
        @NotNull(message = "Choose a level")
        @Pattern(regexp = "DIPLOMA|UNDERGRADUATE|POSTGRADUATE", message = "Invalid level") String educationLevel,
        @Min(1) @Max(6) Integer minYear,
        @Min(1) @Max(6) Integer maxYear,
        @DecimalMin("0") @DecimalMax(value = "100", message = "Percentage must be 0 to 100") @Digits(integer = 3, fraction = 2) BigDecimal minClass12Pct,
        @Min(2000) @Max(2100) Integer minClass12Year,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal maxFamilyIncome,
        @Pattern(regexp = "MALE|FEMALE", message = "Invalid gender") String gender,
        @Size(max = 60) String domicileState,
        boolean requiresIndianCitizen,
        boolean requiresRegularFulltime,
        @Size(max = 1000) String otherCriteria,
        boolean criteriaComplete,
        LocalDate deadline,
        @NotBlank(message = "Application URL is required") @Size(max = 500)
        @Pattern(regexp = "^https?://\\S+$", message = "Enter a full http(s) URL") String applicationUrl,
        @Size(max = 500) @Pattern(regexp = "^https?://\\S+$", message = "Enter a full http(s) URL") String sourceUrl,
        LocalDate verifiedOn,
        Set<@NotBlank @Size(max = 80) String> courses) { }
