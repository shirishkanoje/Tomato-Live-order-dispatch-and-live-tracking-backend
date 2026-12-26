package com.tomato.live.service;

public interface PaymentService {
    String handle(byte[] rawBody, String signatureHeader);
}