package com.tomato.live.service.impl;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.enums.*;
import com.tomato.live.exception.ApiException;
import com.tomato.live.location.LocationStore;
import com.tomato.live.repository.*;
import com.tomato.live.service.*;
import com.tomato.live.util.Geo;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {
    private final LocationStore store;
    private final OrderRepo orders;
    private final UserRepo users;
    private final TrackingService tracking;
    private final FraudService fraud;
    @Value("${app.fraud.max-speed-kmph}") private double maxSpeed;

    public void ping(long riderId, double lat, double lng) {
        store.find(riderId).ifPresent(prev -> {
            double km = Geo.km(prev.lat(), prev.lng(), lat, lng);
            double secs = Math.max(1, Duration.between(prev.at(), Instant.now()).toMillis() / 1000.0);
            if (km > 1 && km * 3600 / secs > maxSpeed) {
                fraud.record(FraudType.GPS_SPOOF, riderId, "Jumped " + Math.round(km) + " km");
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "GPS_REJECTED", "Impossible movement");
            }
        });
        store.update(riderId, lat, lng);

        for (FoodOrder o : orders.findByRiderIdAndStatusIn(riderId, List.of(OrderStatus.READY, OrderStatus.PICKED_UP))) {
            String channel = "order:" + o.getId();
            if (tracking.watching(channel)) {
                tracking.deliver(new TrackingService.Event(channel, "location",
                        Map.of("lat", lat, "lng", lng, "eta_minutes", etaMinutes(o))));
            }
        }
    }

    public Integer etaMinutes(FoodOrder o) {
        if (o.getStatus() == OrderStatus.DELIVERED) return 0;
        if (o.getRiderId() == null || o.getStatus() == OrderStatus.CANCELLED) return null;
        var pos = store.find(o.getRiderId()).orElse(null);
        if (pos == null) return null;
        double km;
        if (o.getStatus() == OrderStatus.PICKED_UP) {
            km = Geo.km(pos.lat(), pos.lng(), o.getDropLat(), o.getDropLng());
        } else {
            var r = users.findById(o.getRestaurantId()).orElseThrow(ApiException::notFound);
            km = Geo.km(pos.lat(), pos.lng(), r.getLat(), r.getLng())
                    + Geo.km(r.getLat(), r.getLng(), o.getDropLat(), o.getDropLng());
        }
        return (int) Math.ceil(km / 20.0 * 60) + 2;
    }
}