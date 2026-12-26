package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.service.*;
import com.tomato.live.util.CurrentUser;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/riders/{id}")
@PreAuthorize("hasRole('RIDER')")
@RequiredArgsConstructor
public class RiderController {
    private final LocationService location;
    private final DispatchService dispatch;
    private final TrackingService tracking;

    @PostMapping("/location")
    public ResponseEntity<Void> ping(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                     @Valid @RequestBody LatLng body) {
        own(jwt, id);
        location.ping(id, body.lat(), body.lng());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/offers")
    public Offers offers(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        own(jwt, id);
        return dispatch.pending(id);
    }

    @GetMapping(value = "/offers/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        own(jwt, id);
        return tracking.subscribe("rider:" + id, "connected", Map.of("rider_id", id));
    }

    @PostMapping("/offers/{offerId}/accept")
    public OrderView accept(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @PathVariable long offerId) {
        own(jwt, id);
        return dispatch.accept(id, offerId);
    }

    private void own(Jwt jwt, long id) {
        if (CurrentUser.id(jwt) != id) throw new AccessDeniedException("Not your account");
    }
}