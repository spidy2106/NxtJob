package com.jobs.job.google;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="google_link")
class GoogleLink {
    @Id Long ownerId;
    @Column(unique=true,nullable=false) String subject;
    @Column(nullable=false) String email;
    @Column(length=4096) String encryptedRefresh;
    Instant lastSync;
    String status;
    @Version Long version;
    protected GoogleLink() {}
    GoogleLink(Long id,String subject,String email) {
        this.ownerId=id;
        this.subject=subject;
        this.email=email;
    }
}
