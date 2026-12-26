package com.tomato.live.location;

import java.time.Instant;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.location.store", havingValue = "redis")
public class RedisLocationStore implements LocationStore {
    private static final String GEO = "riders:geo";
    private static final String SEEN = "riders:seen";
    private final StringRedisTemplate redis;

    public RedisLocationStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void update(long id, double lat, double lng) {
        String member = String.valueOf(id);
        redis.opsForGeo().add(GEO, new Point(lng, lat), member);
        redis.opsForZSet().add(SEEN, member, Instant.now().getEpochSecond());
    }

    public Optional<Position> find(long id) {
        String member = String.valueOf(id);
        Double seen = redis.opsForZSet().score(SEEN, member);
        if (!online(seen)) return Optional.empty();
        List<Point> p = redis.opsForGeo().position(GEO, member);
        if (p == null || p.isEmpty() || p.get(0) == null) return Optional.empty();
        return Optional.of(new Position(p.get(0).getY(), p.get(0).getX(), Instant.ofEpochSecond(seen.longValue())));
    }

    public List<Nearby> nearby(double lat, double lng, double radiusKm) {
        var result = redis.opsForGeo().search(GEO, GeoReference.fromCoordinate(lng, lat),
                new Distance(radiusKm, RedisGeoCommands.DistanceUnit.KILOMETERS),
                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance().sortAscending().limit(300));
        if (result == null) return List.of();
        return result.getContent().stream()
                .filter(r -> online(redis.opsForZSet().score(SEEN, r.getContent().getName())))
                .map(r -> new Nearby(Long.parseLong(r.getContent().getName()), r.getDistance().getValue()))
                .toList();
    }

    private boolean online(Double seen) {
        return seen != null && seen > Instant.now().getEpochSecond() - OFFLINE_SECONDS;
    }
}