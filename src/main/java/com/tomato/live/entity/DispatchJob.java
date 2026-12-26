package com.tomato.live.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "dispatch_jobs", indexes = @Index(columnList = "failed,nextRunAt"))
@Getter @Setter @NoArgsConstructor
public class DispatchJob {
    @Id
    private Long orderId;

    private Instant nextRunAt;
    private int attempts = 0;
    private boolean failed = false;

    @Column(length = 300)
    private String lastError;

    public DispatchJob(Long orderId) {
        this.orderId = orderId;
        this.nextRunAt = Instant.now();
    }
}