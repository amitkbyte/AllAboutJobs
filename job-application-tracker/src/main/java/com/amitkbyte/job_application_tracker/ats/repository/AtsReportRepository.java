package com.amitkbyte.job_application_tracker.ats.repository;

import com.amitkbyte.job_application_tracker.ats.entity.AtsReport;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtsReportRepository extends JpaRepository<AtsReport, Long> {
    List<AtsReport> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<AtsReport> findByIdAndUserId(Long id, Long userId);
}
