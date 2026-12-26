package com.tomato.live.service;

import com.tomato.live.dto.Dtos.*;

public interface DispatchService {
    void dispatch(long orderId);
    OrderView accept(long riderId, long offerId);
    Offers pending(long riderId);
}