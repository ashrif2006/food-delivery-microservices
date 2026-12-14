package com.example.order;

/**
 * One placed order. The price is copied into the order on purpose: it is what the
 * customer was charged at that moment, so a later menu price change must not
 * rewrite past orders.
 */
public record Order(String customer, String item, double price) {
}
