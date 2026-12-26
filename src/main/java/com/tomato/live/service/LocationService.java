package com.tomato.live.service;

import com.tomato.live.entity.FoodOrder;

public interface LocationService {
    void ping(long riderId, double lat, double lng);
    Integer etaMinutes(FoodOrder order);
}