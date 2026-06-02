package com.offerpilot.application;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationTimelineRepository extends JpaRepository<ApplicationTimeline, Long> {

    List<ApplicationTimeline> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    void deleteByApplicationId(Long applicationId);
}
