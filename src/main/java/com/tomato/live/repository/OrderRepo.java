package com.tomato.live.repository;


import com.tomato.live.entity.FoodOrder;
import com.tomato.live.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OrderRepo extends JpaRepository<FoodOrder, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from FoodOrder o where o.id = :id")
    Optional<FoodOrder> lockById(Long id);

    Optional<FoodOrder> findByCustomerIdAndIdempotencyKey(Long customerId, String key);
    Optional<FoodOrder> findTopByCustomerIdOrderByIdDesc(Long customerId);
    long countByCustomerIdAndCreatedAtAfter(Long customerId, Instant after);
    List<FoodOrder> findByRiderIdAndStatusIn(Long riderId, List<OrderStatus> statuses);
    boolean existsByRiderIdAndRestaurantIdAndStatus(Long riderId, Long restaurantId, OrderStatus status);
    List<FoodOrder> findTop100ByStatusInAndCreatedAtBefore(List<OrderStatus> statuses, Instant before);
}
