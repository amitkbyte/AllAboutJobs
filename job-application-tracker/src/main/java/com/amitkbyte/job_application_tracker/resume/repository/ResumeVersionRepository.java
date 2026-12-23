package com.amitkbyte.job_application_tracker.resume.repository;

import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeVersionRepository extends JpaRepository<ResumeVersion, Long> {
    List<ResumeVersion> findAllByUserIdOrderByUploadedAtDesc(Long userId);
    Optional<ResumeVersion> findByIdAndUserId(Long id, Long userId);
    Optional<ResumeVersion> findTopByUserIdOrderByUploadedAtDesc(Long userId);
}
