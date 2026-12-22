package com.scholarshipfinder.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "education_level")
    private String educationLevel;
    @Column(name = "course")
    private String course;
    @Column(name = "year_of_study")
    private Integer yearOfStudy;
    @Column(name = "class12_pct")
    private BigDecimal class12Pct;
    @Column(name = "class12_year")
    private Integer class12Year;
    @Column(name = "family_income")
    private BigDecimal familyIncome;
    @Column(name = "gender")
    private String gender;
    @Column(name = "domicile_state")
    private String domicileState;
    @Column(name = "indian_citizen")
    private boolean indianCitizen;
    @Column(name = "regular_fulltime")
    private boolean regularFulltime;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }
    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = course; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public void setYearOfStudy(Integer yearOfStudy) { this.yearOfStudy = yearOfStudy; }
    public BigDecimal getClass12Pct() { return class12Pct; }
    public void setClass12Pct(BigDecimal class12Pct) { this.class12Pct = class12Pct; }
    public Integer getClass12Year() { return class12Year; }
    public void setClass12Year(Integer class12Year) { this.class12Year = class12Year; }
    public BigDecimal getFamilyIncome() { return familyIncome; }
    public void setFamilyIncome(BigDecimal familyIncome) { this.familyIncome = familyIncome; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getDomicileState() { return domicileState; }
    public void setDomicileState(String domicileState) { this.domicileState = domicileState; }
    public boolean isIndianCitizen() { return indianCitizen; }
    public void setIndianCitizen(boolean indianCitizen) { this.indianCitizen = indianCitizen; }
    public boolean isRegularFulltime() { return regularFulltime; }
    public void setRegularFulltime(boolean regularFulltime) { this.regularFulltime = regularFulltime; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
