package com.tomato.live.location;


import com.tomato.live.util.Geo;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.location.store", havingValue = "memory", matchIfMissing = true)
public class MemoryLocationStore implements LocationStore {
    private final Map<Long, Position> riders = new ConcurrentHashMap<>();

    public void update(long id, double lat, double lng) {
        riders.put(id, new Position(lat, lng, Instant.now()));
    }

    public Optional<Position> find(long id) {
        return Optional.ofNullable(riders.get(id)).filter(this::online);
    }

    public List<Nearby> nearby(double lat, double lng, double radiusKm) {
        return riders.entrySet().stream()
                .filter(e -> online(e.getValue()))
                .map(e -> new Nearby(e.getKey(), Geo.km(lat, lng, e.getValue().lat(), e.getValue().lng())))
                .filter(n -> n.km() <= radiusKm)
                .sorted(Comparator.comparingDouble(Nearby::km))
                .toList();
    }

    private boolean online(Position p) {
        return p.at().isAfter(Instant.now().minusSeconds(OFFLINE_SECONDS));
    }
}
