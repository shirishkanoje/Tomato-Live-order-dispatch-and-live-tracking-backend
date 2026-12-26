package com.tomato.live.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface TrackingService {
    record Event(String channel, String name, Object data) { }

    SseEmitter subscribe(String channel, String name, Object firstData);
    boolean watching(String channel);
    void deliver(Event event);
}