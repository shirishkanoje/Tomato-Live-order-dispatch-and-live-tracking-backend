package com.tomato.live.config;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class LoginAttemptGuard {
    private record Attempt(int count, Instant lockedUntil) { }
    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String email) {
        Attempt a = attempts.get(email.toLowerCase());
        return a != null && a.lockedUntil() != null && a.lockedUntil().isAfter(Instant.now());
    }

    public void fail(String email) {
        String key = email.toLowerCase();
        attempts.compute(key, (k, old) -> {
            int count = (old == null ? 0 : old.count()) + 1;
            Instant lock = count >= 5 ? Instant.now().plusSeconds(300) : null; // 5 fail = 5 min block
            return new Attempt(count, lock);
        });
    }

    public void success(String email) {
        attempts.remove(email.toLowerCase());
    }
}