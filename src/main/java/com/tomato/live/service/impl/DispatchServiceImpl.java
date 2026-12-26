package com.tomato.live.service.impl;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.entity.*;
import com.tomato.live.enums.*;
import com.tomato.live.exception.ApiException;
import com.tomato.live.location.LocationStore;
import com.tomato.live.repository.*;
import com.tomato.live.service.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DispatchServiceImpl implements DispatchService {
    private final OrderRepo orders;
    private final OfferRepo offers;
    private final JobRepo jobs;
    private final UserRepo users;
    private final LocationStore store;
    private final LocationService location;
    private final ApplicationEventPublisher events;
    @Value("${app.dispatch.radius-km}") private double radius;
    @Value("${app.dispatch.offer-seconds}") private int offerSeconds;

    @Transactional
    public void dispatch(long orderId) {
        FoodOrder order = orders.lockById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            jobs.deleteById(orderId);
            return;
        }
        Instant now = Instant.now();
        DispatchJob job = jobs.findById(orderId).orElse(null);
        if (job == null || job.getNextRunAt().isAfter(now)) return;

        for (DispatchOffer o : offers.findByOrderIdAndStatus(orderId, OfferStatus.PENDING)) {
            if (o.getExpiresAt().isAfter(now)) {
                job.setNextRunAt(o.getExpiresAt());
                return;
            }
            o.setStatus(OfferStatus.EXPIRED);
        }

        Long riderId = pickRider(order, now);
        if (riderId == null) {
            job.setNextRunAt(now.plusSeconds(5));
            return;
        }
        DispatchOffer offer = new DispatchOffer();
        offer.setOrderId(orderId);
        offer.setRiderId(riderId);
        offer.setExpiresAt(now.plusSeconds(offerSeconds));
        offers.save(offer);
        job.setNextRunAt(offer.getExpiresAt());
        events.publishEvent(new TrackingService.Event("rider:" + riderId, "offer",
                new OfferView(offer.getId(), orderId, offer.getExpiresAt())));
    }

    private Long pickRider(FoodOrder order, Instant now) {
        AppUser restaurant = users.findById(order.getRestaurantId()).orElseThrow(ApiException::notFound);
        double searchRadius = jobs.count() > 20 ? radius * 1.5 : radius; // surge: bada area
        var nearby = store.nearby(restaurant.getLat(), restaurant.getLng(), searchRadius);

        Set<Long> alreadyAsked = offers.findByOrderIdAndCreatedAtAfter(order.getId(), now.minusSeconds(120))
                .stream().map(DispatchOffer::getRiderId).collect(Collectors.toSet());
        Map<Long, AppUser> riders = users.findAllById(nearby.stream().map(LocationStore.Nearby::riderId).toList())
                .stream().filter(u -> u.getRole() == Role.RIDER)
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));

        Long nearest = null;
        for (var n : nearby) {
            AppUser r = riders.get(n.riderId());
            if (r == null || alreadyAsked.contains(r.getId())) continue;
            long waiting = offers.countByRiderIdAndStatusAndExpiresAtAfter(r.getId(), OfferStatus.PENDING, now);
            if (r.getActiveOrders() + waiting >= r.getCapacity()) continue;
            // batching: same restaurant ka order pehle se hai to usi rider ko do
            if (orders.existsByRiderIdAndRestaurantIdAndStatus(r.getId(), restaurant.getId(), OrderStatus.READY)) {
                return r.getId();
            }
            if (nearest == null) nearest = r.getId();
        }
        return nearest;
    }

    @Transactional
    public OrderView accept(long riderId, long offerId) {
        Long orderId = offers.findOrderId(offerId, riderId).orElseThrow(ApiException::notFound);
        FoodOrder order = orders.lockById(orderId).orElseThrow(ApiException::notFound); // pehle lock
        DispatchOffer offer = offers.findById(offerId).orElseThrow(ApiException::notFound);

        if (offer.getStatus() == OfferStatus.ACCEPTED && Objects.equals(order.getRiderId(), riderId)) {
            return OrderView.of(order, location.etaMinutes(order)); // double click safe
        }
        if (offer.getStatus() != OfferStatus.PENDING || !offer.getExpiresAt().isAfter(Instant.now())) {
            throw ApiException.conflict("OFFER_EXPIRED", "Offer is no longer valid");
        }
        if (order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            throw ApiException.conflict("ALREADY_ASSIGNED", "Order is not available");
        }
        if (users.reserveCapacity(riderId) == 0) {
            throw ApiException.conflict("AT_CAPACITY", "Rider cannot take more orders");
        }
        order.setRiderId(riderId);
        offer.setStatus(OfferStatus.ACCEPTED);
        jobs.deleteById(orderId);
        OrderView view = OrderView.of(order, location.etaMinutes(order));
        events.publishEvent(new TrackingService.Event("order:" + orderId, "status", view));
        return view;
    }

    public Offers pending(long riderId) {
        return new Offers(offers.findByRiderIdAndStatusAndExpiresAtAfter(riderId, OfferStatus.PENDING, Instant.now())
                .stream().map(o -> new OfferView(o.getId(), o.getOrderId(), o.getExpiresAt())).toList());
    }
}