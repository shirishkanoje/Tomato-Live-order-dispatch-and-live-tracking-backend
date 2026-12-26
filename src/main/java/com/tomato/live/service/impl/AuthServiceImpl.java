package com.tomato.live.service.impl;

import com.tomato.live.config.LoginAttemptGuard;
import com.tomato.live.dto.Dtos.*;
import com.tomato.live.entity.AppUser;
import com.tomato.live.enums.Role;
import com.tomato.live.exception.ApiException;
import com.tomato.live.repository.UserRepo;
import com.tomato.live.service.AuditService;
import com.tomato.live.service.AuthService;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {
    private final UserRepo users;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwt;
    private final LoginAttemptGuard guard;
    private final AuditService audit;
    private final String dummyHash;

    public AuthServiceImpl(UserRepo users, PasswordEncoder encoder, JwtEncoder jwt,
                           LoginAttemptGuard guard, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.guard = guard;
        this.audit = audit;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public Token register(Register r) {
        if (r.role() == Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admin cannot self-register");
        }
        if (r.role() == Role.RESTAURANT && r.location() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "location is required");
        }
        String email = r.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("EMAIL_TAKEN", "Email already registered");
        }
        AppUser u = new AppUser();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(r.role());
        u.setCapacity(r.role() == Role.RIDER ? 2 : 0);
        if (r.location() != null) {
            u.setLat(r.location().lat());
            u.setLng(r.location().lng());
        }
        users.save(u);
        audit.log(u.getId(), "REGISTER", "USER:" + u.getId(), "Role: " + u.getRole());
        return new Token(u.getId(), issue(u), u.getRole());
    }

    @Override
    public Token login(Login r) {
        String email = r.email().toLowerCase(Locale.ROOT);

        if (guard.isBlocked(email)) {
            audit.log(null, "LOGIN_BLOCKED", email, "Brute-force lock active");
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "LOCKED",
                    "Too many failed attempts. Try after 5 minutes.");
        }

        AppUser u = users.findByEmail(email).orElse(null);
        // user na ho tab bhi hash check, taaki timing se email pata na chale
        boolean ok = encoder.matches(r.password(), u == null ? dummyHash : u.getPasswordHash());
        if (u == null || !ok) {
            guard.fail(email);
            audit.log(u != null ? u.getId() : null, "LOGIN_FAILED", email, "Invalid credentials");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Invalid email or password");
        }

        guard.success(email);
        audit.log(u.getId(), "LOGIN_SUCCESS", "USER:" + u.getId(), "Logged in");
        return new Token(u.getId(), issue(u), u.getRole());
    }

    @Override
    public String issue(AppUser u) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("tomato-live").subject(String.valueOf(u.getId()))
                .claim("role", u.getRole().name())
                .issuedAt(now).expiresAt(now.plus(Duration.ofHours(12)))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}