package com.tomato.live.enums;

public enum DelayReason {
    NONE, AWAITING_PAYMENT, RESTAURANT_NOT_ACCEPTED, FOOD_PREPARING,
    NO_RIDER_AVAILABLE, RIDER_GOING_TO_RESTAURANT, RIDER_ON_THE_WAY;

    public static DelayReason of(OrderStatus status, PaymentStatus payment, boolean hasRider) {
        return switch (status) {
            case PLACED -> payment == PaymentStatus.PENDING ? AWAITING_PAYMENT : RESTAURANT_NOT_ACCEPTED;
            case ACCEPTED -> FOOD_PREPARING;
            case READY -> hasRider ? RIDER_GOING_TO_RESTAURANT : NO_RIDER_AVAILABLE;
            case PICKED_UP -> RIDER_ON_THE_WAY;
            case DELIVERED, CANCELLED -> NONE;
        };
    }
}
