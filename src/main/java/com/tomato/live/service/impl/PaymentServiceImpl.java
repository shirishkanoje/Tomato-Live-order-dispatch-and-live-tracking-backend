package com.tomato.live.service.impl;

import com.tomato.live.entity.PaymentEvent;
import com.tomato.live.enums.*;
import com.tomato.live.exception.ApiException;
import com.tomato.live.repository.*;
import com.tomato.live.service.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    record Data(Long orderId, BigDecimal amount) { }
    record Webhook(String id, String type, Data data) { }

    private final OrderRepo orders;
    private final PaymentEventRepo paymentEvents;
    private final FraudService fraud;
    private final ObjectMapper mapper;
    private final TransactionTemplate tx;
    @Value("${app.webhook.secret}") private String secret;

    public String handle(byte[] raw, String header) {
        verify(raw, header);
        Webhook hook;
        try {
            hook = mapper.readValue(raw, Webhook.class);
        } catch (JacksonException e) {
            throw bad("Invalid payload");
        }
        if (hook.id() == null || hook.id().length() > 100 || hook.data() == null
                || hook.data().orderId() == null || hook.data().amount() == null) {
            throw bad("Missing fields");
        }
        if (!"payment.succeeded".equals(hook.type())) return "ignored";

        return tx.execute(s -> {
            var order = orders.lockById(hook.data().orderId()).orElseThrow(ApiException::notFound);
            if (paymentEvents.existsById(hook.id())) {
                fraud.record(FraudType.REPLAY_WEBHOOK, order.getCustomerId(), "Event " + hook.id());
                return "duplicate";
            }
            if (order.getTotal().compareTo(hook.data().amount()) != 0) {
                fraud.record(FraudType.AMOUNT_MISMATCH, order.getCustomerId(), "Order " + order.getId());
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "AMOUNT_MISMATCH", "Amount does not match");
            }
            if (order.getStatus() == OrderStatus.CANCELLED) {
                throw ApiException.conflict("ORDER_CANCELLED", "Order is cancelled");
            }
            if (order.getPaymentStatus() == PaymentStatus.PAID) return "duplicate";
            order.setPaymentStatus(PaymentStatus.PAID);
            paymentEvents.save(new PaymentEvent(hook.id(), order.getId()));
            return "processed";
        });
    }

    private void verify(byte[] raw, String header) {
        String t = null, v1 = null;
        if (header != null) {
            for (String part : header.split(",")) {
                if (part.startsWith("t=")) t = part.substring(2);
                if (part.startsWith("v1=")) v1 = part.substring(3);
            }
        }
        if (t == null || v1 == null || !t.matches("\\d{1,12}")
                || Math.abs(Instant.now().getEpochSecond() - Long.parseLong(t)) > 300) {
            throw reject();
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((t + ".").getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(mac.doFinal(raw));
            if (!MessageDigest.isEqual(expected.getBytes(), v1.getBytes())) throw reject(); // constant time
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private ApiException reject() {
        fraud.record(FraudType.FORGED_SIGNATURE, null, "Webhook signature rejected");
        return new ApiException(HttpStatus.UNAUTHORIZED, "BAD_SIGNATURE", "Signature verification failed");
    }

    private ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", msg);
    }
}