package com.scholarshipfinder.repository;

import com.scholarshipfinder.entity.ScholarshipAward;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipAwardRepository extends JpaRepository<ScholarshipAward, Long> {
    List<ScholarshipAward> findByUserIdOrderByIdDesc(Long userId);
    boolean existsByUserIdAndScholarshipId(Long userId, Long scholarshipId);
}
