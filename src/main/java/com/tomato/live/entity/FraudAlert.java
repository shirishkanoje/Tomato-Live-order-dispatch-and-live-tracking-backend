package com.tomato.live.entity;


import com.tomato.live.enums.FraudType;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "fraud_alerts")
@Getter @Setter @NoArgsConstructor
public class FraudAlert{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private FraudType type;

    private Long userId;

    @Column(length = 500)
    private String details;

    private Instant createdAt = Instant.now();
}
