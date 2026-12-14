package com.example.menu;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

/**
 * The Restaurant team's data. The menu and its prices live here and nowhere else,
 * so no other service can change them or read them behind this team's back.
 *
 * In-memory storage is enough for this exercise. In production this class would talk
 * to the menu database, which only this service owns (Database per Service).
 */
@Service
public class MenuService {

    private final Map<String, Double> prices = new HashMap<>(Map.of(
            "pizza", 120.0,
            "burger", 90.0
    ));

    public Optional<Double> priceOf(String item) {
        return Optional.ofNullable(prices.get(item));
    }
}
