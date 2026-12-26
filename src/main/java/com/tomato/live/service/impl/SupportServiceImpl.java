package com.tomato.live.service.impl;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.enums.*;
import com.tomato.live.exception.ApiException;
import com.tomato.live.repository.OrderRepo;
import com.tomato.live.service.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupportServiceImpl implements SupportService {
    private final OrderService orderService;
    private final OrderRepo orders;
    private final ObjectMapper mapper;
    @Value("${app.ai.url}") private String url;   // OpenAI-compatible chat/completions URL
    @Value("${app.ai.key}") private String key;
    @Value("${app.ai.model}") private String model;

    public Answer ask(long userId, Role role, Ask req) {
        Long id = req.orderId() != null ? req.orderId()
                : orders.findTopByCustomerIdOrderByIdDesc(userId).orElseThrow(ApiException::notFound).getId();
        OrderView view = orderService.get(userId, role, id); // ownership check yahin
        DelayReason reason = DelayReason.of(view.status(), view.paymentStatus(), view.riderId() != null);

        String safe = "Order " + id + " is " + view.status() + ". Reason: "
                + reason.name().replace('_', ' ').toLowerCase()
                + (view.etaMinutes() == null ? ". ETA is not available yet." : ". ETA about "
                + view.etaMinutes() + " minutes.");
        if (!key.isBlank() && !url.isBlank()) {
            try {
                String ai = askModel(req.question(), safe);
                if (grounded(ai, view.status())) {
                    return new Answer(id, view.status(), reason, view.etaMinutes(), ai, "ai");
                }
            } catch (Exception e) {
                log.warn("AI provider failed: {}", e.getClass().getSimpleName());
            }
        }
        return new Answer(id, view.status(), reason, view.etaMinutes(), safe, "rules");
    }

    private String askModel(String question, String facts) {
        List<Object> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content",
                "You are order support. Always call get_order_facts and answer only from its result. Never guess."));
        messages.add(Map.of("role", "user", "content", question));
        var tools = List.of(Map.of("type", "function", "function", Map.of(
                "name", "get_order_facts", "description", "Real status, delay reason and ETA of the user's order",
                "parameters", Map.of("type", "object", "properties", Map.of()))));

        JsonNode first = call(Map.of("model", model, "messages", messages, "tools", tools));
        JsonNode calls = first.path("tool_calls");
        if (calls.isEmpty()) return "";
        messages.add(first);
        for (JsonNode c : calls) {
            messages.add(Map.of("role", "tool", "tool_call_id", c.path("id").asString(""), "content", facts));
        }
        return call(Map.of("model", model, "messages", messages, "tools", tools)).path("content").asString("");
    }

    private JsonNode call(Map<String, Object> body) {
        String response = RestClient.create().post().uri(url)
                .header("Authorization", "Bearer " + key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        return mapper.readTree(response).path("choices").path(0).path("message");
    }

    private boolean grounded(String answer, OrderStatus actual) {
        if (answer.isBlank()) return false;
        String text = answer.toLowerCase().replace('_', ' ');
        return Arrays.stream(OrderStatus.values()).filter(s -> s != actual)
                .noneMatch(s -> text.contains(s.name().toLowerCase().replace('_', ' ')));
    }
}