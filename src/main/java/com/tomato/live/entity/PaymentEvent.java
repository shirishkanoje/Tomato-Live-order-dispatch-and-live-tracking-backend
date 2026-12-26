package com.tomato.live.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "payment_events")
@Getter @Setter @NoArgsConstructor
public class PaymentEvent {
    @Id
    @Column(length = 100)
    private String eventId;

    private Long orderId;
    private Instant processedAt = Instant.now();

    public PaymentEvent(String eventId, Long orderId) {
        this.eventId = eventId;
        this.orderId = orderId;
    }
}
