package com.offerpilot.application;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByUserIdOrderByUpdatedAtDesc(Long userId);

    long countByUserIdAndStatus(Long userId, ApplicationStatus status);

    List<JobApplication> findTop8ByUserIdAndDeadlineGreaterThanEqualOrderByDeadlineAsc(Long userId, LocalDate today);
}
