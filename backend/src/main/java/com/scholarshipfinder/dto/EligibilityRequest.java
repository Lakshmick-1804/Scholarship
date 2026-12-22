package com.scholarshipfinder.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record EligibilityRequest(
        @NotBlank(message = "Choose your level") String educationLevel,
        @NotBlank(message = "Choose your course") String course,
        @NotNull(message = "Enter your year of study") @Min(1) @Max(6) Integer yearOfStudy,
        @NotNull(message = "Enter your Class 12 percentage") @DecimalMin("0") @DecimalMax("100") BigDecimal class12Pct,
        @NotNull(message = "Enter your Class 12 passing year") @Min(2000) @Max(2100) Integer class12Year,
        @NotNull(message = "Enter family income") @PositiveOrZero BigDecimal familyIncome,
        String gender,
        String domicileState,
        boolean indianCitizen,
        boolean regularFulltime) { }
