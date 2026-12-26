package com.tomato.live.location;


import java.time.Instant;
import java.util.*;

public interface LocationStore {
    int OFFLINE_SECONDS = 60;

    record Position(double lat, double lng, Instant at) { }
    record Nearby(long riderId, double km) { }

    void update(long riderId, double lat, double lng);
    Optional<Position> find(long riderId);          // offline ho to empty
    List<Nearby> nearby(double lat, double lng, double radiusKm); // nearest first
}