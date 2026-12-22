package com.amitkbyte.job_application_tracker.application.repository;

import com.amitkbyte.job_application_tracker.application.entity.GmailConnection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GmailConnectionRepository extends JpaRepository<GmailConnection, Long> {}
