package com.scholarshipfinder.repository;

import com.scholarshipfinder.entity.SavedScholarship;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedScholarshipRepository extends JpaRepository<SavedScholarship, Long> {
    List<SavedScholarship> findByUserIdOrderByIdDesc(Long userId);
    Optional<SavedScholarship> findByUserIdAndScholarshipId(Long userId, Long scholarshipId);

    List<SavedScholarship> findByScholarshipId(Long scholarshipId);

    /** Saved entries whose deadline falls in the reminder window. */
    List<SavedScholarship> findByScholarshipDeadlineBetween(LocalDate from, LocalDate to);
}
