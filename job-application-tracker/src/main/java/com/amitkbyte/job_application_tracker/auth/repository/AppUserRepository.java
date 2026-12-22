package com.amitkbyte.job_application_tracker.auth.repository;

import com.amitkbyte.job_application_tracker.auth.entity.AppUser;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
}
