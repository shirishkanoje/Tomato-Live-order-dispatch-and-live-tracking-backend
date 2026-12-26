package com.tomato.live.util;


import com.tomato.live.enums.Role;
import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentUser {
    private CurrentUser() { }

    public static long id(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
    public static Role role(Jwt jwt) { return Role.valueOf(jwt.getClaimAsString("role")); }
}