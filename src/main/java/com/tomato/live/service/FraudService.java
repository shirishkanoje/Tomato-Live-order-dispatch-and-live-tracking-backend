package com.tomato.live.service;


import com.tomato.live.enums.FraudType;

public interface FraudService {
    void record(FraudType type, Long userId, String details);
}