package com.amitkbyte.job_application_tracker.application.repository;

import com.amitkbyte.job_application_tracker.application.entity.ApplicationActivity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationActivityRepository extends JpaRepository<ApplicationActivity, Long> {
    List<ApplicationActivity> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
