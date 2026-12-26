package com.tomato.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.tomato.live.entity.*;
import com.tomato.live.enums.*;
import com.tomato.live.repository.*;
import com.tomato.live.service.DispatchService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"app.location.store=memory", "app.dispatch.worker-enabled=false"})
class DispatchRaceTest {
    @Autowired UserRepo users;
    @Autowired OrderRepo orders;
    @Autowired OfferRepo offers;
    @Autowired DispatchService dispatch;

    @Test
    void oneOrderNeverGetsTwoRiders() throws Exception {
        long order = order();
        long a = rider(), b = rider();
        assertEquals(1, race(a, offer(order, a), b, offer(order, b)));
    }

    @Test
    void riderNeverExceedsCapacity() throws Exception {
        long r = rider();
        assertEquals(1, race(r, offer(order(), r), r, offer(order(), r)));
    }

    private int race(long r1, long o1, long r2, long o2) throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (long[] p : new long[][]{{r1, o1}, {r2, o2}}) {
                results.add(pool.submit(() -> {
                    start.await();
                    try { dispatch.accept(p[0], p[1]); return true; }
                    catch (com.tomato.live.exception.ApiException e) { return false; }
                }));
            }
            start.countDown();
            int wins = 0;
            for (var f : results) if (f.get()) wins++;
            return wins;
        }
    }

    private long rider() {
        AppUser u = new AppUser();
        u.setEmail(UUID.randomUUID() + "@test.local");
        u.setPasswordHash("x");
        u.setRole(Role.RIDER);
        u.setCapacity(1);
        return users.save(u).getId();
    }

    private long order() {
        FoodOrder o = new FoodOrder();
        o.setCustomerId(1L);
        o.setRestaurantId(1L);
        o.setStatus(OrderStatus.READY);
        o.setPaymentStatus(PaymentStatus.PAID);
        o.setTotal(BigDecimal.TEN);
        o.setIdempotencyKey(UUID.randomUUID().toString());
        o.setRequestHash("x");
        return orders.save(o).getId();
    }

    private long offer(long orderId, long riderId) {
        DispatchOffer f = new DispatchOffer();
        f.setOrderId(orderId);
        f.setRiderId(riderId);
        f.setExpiresAt(Instant.now().plusSeconds(30));
        return offers.save(f).getId();
    }
}