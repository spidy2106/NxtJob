package com.jobs.job.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor
@Table(name="job_match",uniqueConstraints=@UniqueConstraint(columnNames={"owner_id","job_id"}))
public class JobMatch {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) @JoinColumn(name="owner_id")
    private User owner;
    @ManyToOne(optional=false) @JoinColumn(name="job_id")
    private Job job;
    private int score;
    private boolean saved;
    private Instant matchedAt;

    public JobMatch(User owner, Job job, int score) {
        this.owner=owner;
        this.job=job;
        this.score=score;
        this.matchedAt=Instant.now();
    }
}
