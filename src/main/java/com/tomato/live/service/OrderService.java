package com.tomato.live.service;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.enums.*;

public interface OrderService {
    Created create(long customerId, String key, CreateOrder request);
    OrderView get(long userId, Role role, long orderId);
    OrderView changeStatus(long userId, Role role, long orderId, OrderStatus target);
}