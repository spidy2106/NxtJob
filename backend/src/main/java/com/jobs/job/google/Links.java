package com.jobs.job.google;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Links extends JpaRepository<GoogleLink,Long> {
    Optional<GoogleLink> findBySubject(String subject);
    List<GoogleLink> findByEncryptedRefreshIsNotNull();
}
