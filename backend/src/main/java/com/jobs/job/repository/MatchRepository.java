package com.jobs.job.repository;

import com.jobs.job.entity.JobMatch;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface MatchRepository extends JpaRepository<JobMatch,Long> {
    void deleteByOwner_IdAndJob_JobId(Long owner, String jobId);
    @EntityGraph(attributePaths={"job"})
    List<JobMatch> findByOwner_IdOrderByMatchedAtDesc(Long owner);
    Optional<JobMatch> findByIdAndOwner_Id(Long id, Long owner);
}
