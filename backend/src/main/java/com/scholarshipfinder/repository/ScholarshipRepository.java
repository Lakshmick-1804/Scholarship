package com.scholarshipfinder.repository;

import com.scholarshipfinder.entity.Scholarship;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipRepository extends JpaRepository<Scholarship, Long> {
    @Query("""
        select s from Scholarship s
        where (:q is null or lower(s.name) like :q or lower(s.provider) like :q)
          and (:level is null or s.educationLevel = :level)
          and (:course is null or s.courses is empty or :course member of s.courses)
          and (:openOnly = false or s.deadline is null or s.deadline >= :today)
          and (:maxIncome is null or s.maxFamilyIncome is null or s.maxFamilyIncome >= :maxIncome)
        order by case when s.deadline is null then 1 else 0 end, s.deadline, s.name
        """)
    List<Scholarship> search(@Param("q") String q, @Param("level") String level,
                             @Param("course") String course, @Param("openOnly") boolean openOnly,
                             @Param("maxIncome") BigDecimal maxIncome,
                             @Param("today") LocalDate today);

    List<Scholarship> findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate today);

    boolean existsByNameAndProviderAndIdNot(String name, String provider, Long id);

    boolean existsByNameAndProvider(String name, String provider);
}
