package com.tomato.live.repository;


import com.tomato.live.entity.DispatchOffer;
import com.tomato.live.enums.OfferStatus;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OfferRepo extends JpaRepository<DispatchOffer, Long> {
    List<DispatchOffer> findByRiderIdAndStatusAndExpiresAtAfter(Long riderId, OfferStatus status, Instant now);
    long countByRiderIdAndStatusAndExpiresAtAfter(Long riderId, OfferStatus status, Instant now);
    List<DispatchOffer> findByOrderIdAndStatus(Long orderId, OfferStatus status);
    List<DispatchOffer> findByOrderIdAndCreatedAtAfter(Long orderId, Instant after);

    @Query("select o.orderId from DispatchOffer o where o.id = :id and o.riderId = :riderId")
    Optional<Long> findOrderId(Long id, Long riderId);
}