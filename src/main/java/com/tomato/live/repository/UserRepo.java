package com.tomato.live.repository;


import com.tomato.live.entity.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface UserRepo extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);

    @Modifying(flushAutomatically = true)
    @Query("update AppUser u set u.activeOrders = u.activeOrders + 1 where u.id = :id and u.activeOrders < u.capacity")
    int reserveCapacity(Long id);

    @Modifying(flushAutomatically = true)
    @Query("update AppUser u set u.activeOrders = u.activeOrders - 1 where u.id = :id and u.activeOrders > 0")
    int releaseCapacity(Long id);
}
