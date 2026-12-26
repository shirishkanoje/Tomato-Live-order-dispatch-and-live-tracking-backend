package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/register")
    public Token register(@Valid @RequestBody Register body) { return auth.register(body); }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Login body) { return auth.login(body); }
}