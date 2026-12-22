package com.scholarshipfinder.repository;

import com.scholarshipfinder.entity.Notification;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    // An explicit query is needed: Spring would read "daysBefore" in a method name as "days is before".
    @Query("""
        select n from Notification n
        where n.user.id = :userId and n.scholarship.id = :scholarshipId
          and n.deadline = :deadline and n.daysBefore = :daysBefore
        """)
    Optional<Notification> findByUserIdAndScholarshipIdAndDeadlineAndDaysBefore(
            @Param("userId") Long userId, @Param("scholarshipId") Long scholarshipId,
            @Param("deadline") LocalDate deadline, @Param("daysBefore") int daysBefore);

    long countByUserIdAndStatus(Long userId, String status);
}
