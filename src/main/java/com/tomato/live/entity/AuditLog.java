package com.tomato.live.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "audit_logs", indexes = @Index(columnList = "userId,createdAt"))
@Getter @Setter @NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(length = 120)
    private String target;

    @Column(length = 300)
    private String details;

    private Instant createdAt = Instant.now();
}