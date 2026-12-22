package com.scholarshipfinder.repository;

import com.scholarshipfinder.entity.PasswordReset;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordResetRepository extends JpaRepository<PasswordReset, Long> {
    Optional<PasswordReset> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update PasswordReset p set p.usedAt = :now where p.user.id = :userId and p.usedAt is null")
    void invalidateOpenTokens(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
