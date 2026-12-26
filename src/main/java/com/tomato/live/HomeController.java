package com.tomato.live.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, Object> welcome() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("service", "Tomato Live Backend");
        response.put("status", "RUNNING");
        response.put("message", "Welcome to Tomato Live Order Dispatch & Live Tracking API. Please check all endpoints in Swagger UI.");
        response.put("swagger_ui", "/docs");
        response.put("openapi_json", "/v3/api-docs");
        response.put("health_check", "/health");
        return response;
    }
}
