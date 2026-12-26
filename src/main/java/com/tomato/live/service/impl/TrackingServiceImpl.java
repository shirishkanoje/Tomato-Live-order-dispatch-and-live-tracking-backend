package com.tomato.live.service.impl;

import com.tomato.live.exception.ApiException;
import com.tomato.live.service.TrackingService;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class TrackingServiceImpl implements TrackingService {
    private final Map<String, List<SseEmitter>> channels = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String channel, String name, Object firstData) {
        var list = channels.computeIfAbsent(channel, k -> new CopyOnWriteArrayList<>());
        if (list.size() >= 5) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_STREAMS", "Too many open streams");
        }
        SseEmitter emitter = new SseEmitter(30 * 60_000L);
        Runnable remove = () -> list.remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        list.add(emitter);
        send(list, emitter, SseEmitter.event().name(name).data(firstData));
        return emitter;
    }

    public boolean watching(String channel) {
        return !channels.getOrDefault(channel, List.of()).isEmpty();
    }

    @TransactionalEventListener(fallbackExecution = true) // DB commit ke baad hi notify
    public void deliver(Event e) {
        var list = channels.getOrDefault(e.channel(), List.of());
        list.forEach(em -> send(list, em, SseEmitter.event().name(e.name()).data(e.data())));
    }

    @Scheduled(fixedRate = 15_000)
    public void heartbeat() {
        channels.values().forEach(list ->
                list.forEach(em -> send(list, em, SseEmitter.event().comment("ping"))));
    }

    private void send(List<SseEmitter> list, SseEmitter em, SseEmitter.SseEventBuilder event) {
        try {
            em.send(event);
        } catch (Exception ex) {
            list.remove(em);
        }
    }
}