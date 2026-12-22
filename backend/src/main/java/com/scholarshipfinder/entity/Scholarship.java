package com.scholarshipfinder.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "scholarships")
public class Scholarship {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;
    @Column(name = "provider")
    private String provider;
    @Column(name = "description")
    private String description;
    @Column(name = "amount")
    private BigDecimal amount;
    @Column(name = "amount_note")
    private String amountNote;
    @Column(name = "education_level")
    private String educationLevel;
    @Column(name = "min_year")
    private Integer minYear;
    @Column(name = "max_year")
    private Integer maxYear;
    @Column(name = "min_class12_pct")
    private BigDecimal minClass12Pct;
    @Column(name = "min_class12_year")
    private Integer minClass12Year;
    @Column(name = "max_family_income")
    private BigDecimal maxFamilyIncome;
    @Column(name = "gender")
    private String gender;
    @Column(name = "domicile_state")
    private String domicileState;
    @Column(name = "requires_indian_citizen")
    private boolean requiresIndianCitizen;
    @Column(name = "requires_regular_fulltime")
    private boolean requiresRegularFulltime;
    @Column(name = "other_criteria")
    private String otherCriteria;
    @Column(name = "criteria_complete")
    private boolean criteriaComplete;
    @Column(name = "deadline")
    private LocalDate deadline;
    @Column(name = "application_url")
    private String applicationUrl;
    @Column(name = "source_url")
    private String sourceUrl;
    @Column(name = "verified_on")
    private LocalDate verifiedOn;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "scholarship_courses", joinColumns = @JoinColumn(name = "scholarship_id"))
    @Column(name = "course")
    private Set<String> courses = new java.util.HashSet<>();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getAmountNote() { return amountNote; }
    public void setAmountNote(String amountNote) { this.amountNote = amountNote; }
    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }
    public Integer getMinYear() { return minYear; }
    public void setMinYear(Integer minYear) { this.minYear = minYear; }
    public Integer getMaxYear() { return maxYear; }
    public void setMaxYear(Integer maxYear) { this.maxYear = maxYear; }
    public BigDecimal getMinClass12Pct() { return minClass12Pct; }
    public void setMinClass12Pct(BigDecimal minClass12Pct) { this.minClass12Pct = minClass12Pct; }
    public Integer getMinClass12Year() { return minClass12Year; }
    public void setMinClass12Year(Integer minClass12Year) { this.minClass12Year = minClass12Year; }
    public BigDecimal getMaxFamilyIncome() { return maxFamilyIncome; }
    public void setMaxFamilyIncome(BigDecimal maxFamilyIncome) { this.maxFamilyIncome = maxFamilyIncome; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getDomicileState() { return domicileState; }
    public void setDomicileState(String domicileState) { this.domicileState = domicileState; }
    public boolean isRequiresIndianCitizen() { return requiresIndianCitizen; }
    public void setRequiresIndianCitizen(boolean requiresIndianCitizen) { this.requiresIndianCitizen = requiresIndianCitizen; }
    public boolean isRequiresRegularFulltime() { return requiresRegularFulltime; }
    public void setRequiresRegularFulltime(boolean requiresRegularFulltime) { this.requiresRegularFulltime = requiresRegularFulltime; }
    public String getOtherCriteria() { return otherCriteria; }
    public void setOtherCriteria(String otherCriteria) { this.otherCriteria = otherCriteria; }
    public boolean isCriteriaComplete() { return criteriaComplete; }
    public void setCriteriaComplete(boolean criteriaComplete) { this.criteriaComplete = criteriaComplete; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getApplicationUrl() { return applicationUrl; }
    public void setApplicationUrl(String applicationUrl) { this.applicationUrl = applicationUrl; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public LocalDate getVerifiedOn() { return verifiedOn; }
    public void setVerifiedOn(LocalDate verifiedOn) { this.verifiedOn = verifiedOn; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Set<String> getCourses() { return courses; }
    public void setCourses(Set<String> courses) { this.courses = courses; }
}
