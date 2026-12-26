package com.tomato.live.service.impl;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.entity.*;
import com.tomato.live.enums.*;
import com.tomato.live.exception.ApiException;
import com.tomato.live.location.LocationStore;
import com.tomato.live.repository.*;
import com.tomato.live.service.*;
import com.tomato.live.util.Geo;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderRepo orders;
    private final UserRepo users;
    private final OfferRepo offers;
    private final JobRepo jobs;
    private final LocationService location;
    private final LocationStore store;
    private final FraudService fraud;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;
    @Value("${app.fraud.max-orders-per-10-min}") private int maxOrders;
    @Value("${app.delivery.geofence-meters}") private int geofence;

    public Created create(long customerId, String key, CreateOrder req) {
        if (!key.matches("[A-Za-z0-9_-]{1,100}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BAD_KEY", "Invalid Idempotency-Key");
        }
        String hash = sha256(req.toString());
        var existing = orders.findByCustomerIdAndIdempotencyKey(customerId, key);
        if (existing.isPresent()) return replay(existing.get(), hash);

        if (orders.countByCustomerIdAndCreatedAtAfter(customerId, Instant.now().minusSeconds(600)) >= maxOrders) {
            fraud.record(FraudType.ORDER_VELOCITY, customerId, "Too many orders");
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ORDER_LIMIT", "Too many orders, try later");
        }
        try {
            return tx.execute(s -> {
                users.findById(req.restaurantId()).filter(u -> u.getRole() == Role.RESTAURANT)
                        .orElseThrow(ApiException::notFound);
                FoodOrder o = new FoodOrder();
                o.setCustomerId(customerId);
                o.setRestaurantId(req.restaurantId());
                o.setTotal(req.items().stream()
                        .map(i -> i.itemCode().price().multiply(BigDecimal.valueOf(i.quantity())))
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                o.setItems(req.items().stream().map(i -> i.itemCode() + "x" + i.quantity()).toList().toString());
                o.setDropLat(req.drop().lat());
                o.setDropLng(req.drop().lng());
                o.setIdempotencyKey(key);
                o.setRequestHash(hash);
                orders.saveAndFlush(o);
                return new Created(OrderView.of(o, null), true);
            });
        } catch (DataIntegrityViolationException e) { // same time double click
            return replay(orders.findByCustomerIdAndIdempotencyKey(customerId, key).orElseThrow(() -> e), hash);
        }
    }

    private Created replay(FoodOrder o, String hash) {
        if (!o.getRequestHash().equals(hash)) {
            fraud.record(FraudType.IDEMPOTENCY_MISUSE, o.getCustomerId(), "Key reused for order " + o.getId());
            throw ApiException.conflict("IDEMPOTENCY_CONFLICT", "Key already used with a different request");
        }
        return new Created(OrderView.of(o, location.etaMinutes(o)), false);
    }

    public OrderView get(long userId, Role role, long orderId) {
        FoodOrder o = orders.findById(orderId).filter(x -> visible(x, userId, role))
                .orElseThrow(ApiException::notFound);
        return OrderView.of(o, location.etaMinutes(o));
    }

    @Transactional
    public OrderView changeStatus(long userId, Role role, long orderId, OrderStatus target) {
        FoodOrder o = orders.lockById(orderId).filter(x -> visible(x, userId, role))
                .orElseThrow(ApiException::notFound);
        boolean allowed = switch (role) {
            case ADMIN -> true;
            case RESTAURANT -> target == OrderStatus.ACCEPTED || target == OrderStatus.READY
                    || target == OrderStatus.CANCELLED;
            case RIDER -> target == OrderStatus.PICKED_UP || target == OrderStatus.DELIVERED;
            case CUSTOMER -> target == OrderStatus.CANCELLED;
        };
        if (!allowed) throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Role cannot set this status");
        if (o.getStatus() == target) return OrderView.of(o, location.etaMinutes(o)); // double click safe

        boolean lateCancel = target == OrderStatus.CANCELLED
                && ((role == Role.CUSTOMER && o.getStatus() != OrderStatus.PLACED)
                || (role == Role.RESTAURANT && o.getStatus() == OrderStatus.READY));
        if (lateCancel || !o.getStatus().canMoveTo(target)) {
            throw ApiException.conflict("ILLEGAL_TRANSITION", o.getStatus() + " to " + target + " not allowed");
        }
        if (target == OrderStatus.ACCEPTED && o.getPaymentStatus() != PaymentStatus.PAID) {
            throw ApiException.conflict("PAYMENT_REQUIRED", "Order is not paid yet");
        }
        if (target == OrderStatus.PICKED_UP && o.getRiderId() == null) {
            throw ApiException.conflict("NO_RIDER", "No rider assigned");
        }
        if (target == OrderStatus.DELIVERED && geofence > 0 && role == Role.RIDER) {
            var p = store.find(userId).orElseThrow(() -> ApiException.conflict("OFFLINE", "Send location first"));
            if (Geo.km(p.lat(), p.lng(), o.getDropLat(), o.getDropLng()) * 1000 > geofence) {
                throw ApiException.conflict("TOO_FAR", "You are not at the delivery location");
            }
        }
        o.setStatus(target);
        if (target == OrderStatus.READY) jobs.save(new DispatchJob(o.getId()));
        if (target == OrderStatus.CANCELLED) {
            offers.findByOrderIdAndStatus(orderId, OfferStatus.PENDING)
                    .forEach(f -> f.setStatus(OfferStatus.CANCELLED));
            jobs.deleteById(orderId);
        }
        if ((target == OrderStatus.DELIVERED || target == OrderStatus.CANCELLED) && o.getRiderId() != null) {
            users.releaseCapacity(o.getRiderId());
        }
        OrderView view = OrderView.of(o, location.etaMinutes(o));
        events.publishEvent(new TrackingService.Event("order:" + orderId, "status", view));
        return view;
    }

    private boolean visible(FoodOrder o, long userId, Role role) {
        return switch (role) {
            case ADMIN -> true;
            case CUSTOMER -> o.getCustomerId() == userId;
            case RESTAURANT -> o.getRestaurantId() == userId;
            case RIDER -> Objects.equals(o.getRiderId(), userId);
        };
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}