package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.service.SupportService;
import com.tomato.live.util.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class SupportController {
    private final SupportService support;

    @PostMapping("/api/support/ask")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public Answer ask(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Ask body) {
        return support.ask(CurrentUser.id(jwt), CurrentUser.role(jwt), body);
    }
}