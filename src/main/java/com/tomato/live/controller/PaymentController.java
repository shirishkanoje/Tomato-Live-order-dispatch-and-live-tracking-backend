package com.tomato.live.controller;

import com.tomato.live.service.PaymentService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService payments;

    @PostMapping("/api/payments/webhook")
    public Map<String, String> webhook(@RequestBody byte[] raw,
                                       @RequestHeader(value = "X-Signature", required = false) String signature) {
        return Map.of("status", payments.handle(raw, signature));
    }
}