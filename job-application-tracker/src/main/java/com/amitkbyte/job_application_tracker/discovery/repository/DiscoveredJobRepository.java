package com.amitkbyte.job_application_tracker.discovery.repository;

import com.amitkbyte.job_application_tracker.discovery.entity.DiscoveredJob;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscoveredJobRepository extends JpaRepository<DiscoveredJob, Long> {
    boolean existsByUserIdAndExternalId(Long userId, String externalId);
    @Query("select job.externalId from DiscoveredJob job where job.userId = :userId and job.boardKey = :boardKey")
    List<String> findExternalIdsByUserIdAndBoardKey(@Param("userId") Long userId, @Param("boardKey") String boardKey);
    List<DiscoveredJob> findTop500ByUserIdOrderByPostedAtDesc(Long userId);
}
