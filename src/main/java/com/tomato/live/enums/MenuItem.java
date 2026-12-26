package com.tomato.live.enums;


import java.math.BigDecimal;

public enum MenuItem {
    PIZZA(299), BURGER(149), BIRYANI(249), DOSA(99);

    private final BigDecimal price;

    MenuItem(int price) {
        this.price = BigDecimal.valueOf(price);
    }

    public BigDecimal price() {
        return price;
    }
}