package com.amitkbyte.job_application_tracker.application.repository;

import com.amitkbyte.job_application_tracker.application.entity.GmailJobLead;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GmailJobLeadRepository extends JpaRepository<GmailJobLead, Long> {
    boolean existsByUserIdAndGmailMessageId(Long userId, String gmailMessageId);
    List<GmailJobLead> findTop100ByUserIdOrderByReceivedAtDesc(Long userId);
}
