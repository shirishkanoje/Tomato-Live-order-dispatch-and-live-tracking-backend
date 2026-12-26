package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.Delay;
import com.tomato.live.entity.AuditLog;
import com.tomato.live.entity.DispatchJob;
import com.tomato.live.entity.FraudAlert;
import com.tomato.live.enums.*;
import com.tomato.live.repository.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdminController {
    private final FraudRepo fraud;
    private final OrderRepo orders;
    private final AuditLogRepo auditLogs;
    private final JobRepo jobs;

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP"); }

    @GetMapping("/api/admin/fraud")
    @PreAuthorize("hasRole('ADMIN')")
    public List<FraudAlert> alerts() { return fraud.findTop100ByOrderByIdDesc(); }

    @GetMapping("/api/admin/delays")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Delay> delays() {
        var open = List.of(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.READY, OrderStatus.PICKED_UP);
        return orders.findTop100ByStatusInAndCreatedAtBefore(open, Instant.now().minusSeconds(2400)).stream()
                .map(o -> new Delay(o.getId(), o.getStatus(),
                        DelayReason.of(o.getStatus(), o.getPaymentStatus(), o.getRiderId() != null)))
                .toList();
    }
    @GetMapping("/api/admin/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditLog> audit() {
        return auditLogs.findTop100ByOrderByIdDesc();
    }

    @GetMapping("/api/admin/dlq")
    @PreAuthorize("hasRole('ADMIN')")
    public List<DispatchJob> dlq() {
        return jobs.findTop50ByFailedTrueOrderByNextRunAtDesc();
    }
}