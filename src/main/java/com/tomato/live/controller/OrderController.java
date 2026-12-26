package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.service.*;
import com.tomato.live.util.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;
    private final TrackingService tracking;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderView> create(@AuthenticationPrincipal Jwt jwt,
                                            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody CreateOrder body) {
        Created c = orders.create(CurrentUser.id(jwt), key, body);
        return ResponseEntity.status(c.isNew() ? HttpStatus.CREATED : HttpStatus.OK).body(c.order());
    }

    @GetMapping("/{id}")
    public OrderView get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return orders.get(CurrentUser.id(jwt), CurrentUser.role(jwt), id);
    }

    @PostMapping("/{id}/status")
    public OrderView status(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                            @Valid @RequestBody StatusChange body) {
        return orders.changeStatus(CurrentUser.id(jwt), CurrentUser.role(jwt), id, body.status());
    }

    @GetMapping(value = "/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        OrderView now = get(jwt, id); // pehle permission check
        return tracking.subscribe("order:" + id, "status", now);
    }
}