package com.tomato.live.service.impl;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.entity.AppUser;
import com.tomato.live.enums.Role;
import com.tomato.live.repository.UserRepo;
import com.tomato.live.service.*;
import java.util.*;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EvalServiceImpl implements EvalService {
    private final UserRepo users;
    private final AuthService auth;
    private final PasswordEncoder encoder;

    public Actors create(ActorsRequest r) {
        String hash = encoder.encode(UUID.randomUUID().toString()); // ek baar hash, fast
        var riders = make(r.riders(), Role.RIDER, r, hash).stream()
                .map(u -> new RiderActor(u.getId(), auth.issue(u), u.getCapacity())).toList();
        var restaurants = make(r.restaurants(), Role.RESTAURANT, r, hash).stream()
                .map(u -> new Actor(u.getId(), auth.issue(u))).toList();
        var customers = make(r.customers(), Role.CUSTOMER, r, hash).stream()
                .map(u -> new Actor(u.getId(), auth.issue(u))).toList();
        return new Actors(riders, restaurants, customers);
    }

    private List<AppUser> make(int n, Role role, ActorsRequest r, String hash) {
        return users.saveAll(IntStream.range(0, n).mapToObj(i -> {
            AppUser u = new AppUser();
            u.setEmail("eval-" + UUID.randomUUID() + "@eval.local");
            u.setPasswordHash(hash);
            u.setRole(role);
            u.setLat(r.near().lat());
            u.setLng(r.near().lng());
            u.setCapacity(role == Role.RIDER ? r.riderCapacity() : 0);
            return u;
        }).toList());
    }
}