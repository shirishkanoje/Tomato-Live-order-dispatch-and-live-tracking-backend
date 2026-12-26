package com.tomato.live.service;

public interface AuditService {
    void log(Long userId, String action, String target, String details);
}