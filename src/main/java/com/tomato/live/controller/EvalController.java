package com.tomato.live.controller;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.service.EvalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(name = "app.eval.enabled", havingValue = "true")
@RequiredArgsConstructor
public class EvalController {
    private final EvalService eval;

    @PostMapping("/api/eval/actors")
    public Actors actors(@Valid @RequestBody ActorsRequest body) { return eval.create(body); }
}