package com.tomato.live.entity;

import com.tomato.live.enums.OfferStatus;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "dispatch_offers",
        indexes = {
                @Index(columnList = "orderId"),
                @Index(columnList = "riderId,status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class DispatchOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private Long riderId;

    @Enumerated(EnumType.STRING)
    private OfferStatus status = OfferStatus.PENDING;

    private Instant createdAt = Instant.now();
    private Instant expiresAt;
}