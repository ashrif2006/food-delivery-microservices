package com.example.order;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

/**
 * The Orders team's data. Orders live here and nowhere else.
 *
 * In-memory storage is enough for this exercise. In production this list would be
 * the orders database, which only this service owns. Note the honest consequence:
 * two order-service instances do not share this list, so the real version needs a
 * shared database instead of a field in memory (see README, Trade-offs).
 */
@Service
public class OrderService {

    private final MenuClient menuClient;

    // CopyOnWriteArrayList: several requests hit this service at the same time,
    // and a plain ArrayList is not safe to write from more than one thread.
    private final List<Order> orders = new CopyOnWriteArrayList<>();

    public OrderService(MenuClient menuClient) {
        this.menuClient = menuClient;
    }

    /**
     * @return the placed order, or an empty Optional when the item is not on the menu.
     */
    public Optional<Order> place(String customer, String item) {
        return menuClient.priceOf(item).map(price -> {
            Order order = new Order(customer, item, price);
            orders.add(order);
            return order;
        });
    }

    public List<Order> all() {
        return List.copyOf(orders);
    }
}
