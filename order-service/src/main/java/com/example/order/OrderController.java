package com.example.order;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * POST /orders?customer=ahmed&item=pizza
     * The price is not passed in by the caller. It is fetched from menu-service,
     * so the customer cannot send a price of their own.
     */
    @PostMapping("/orders")
    public ResponseEntity<String> order(@RequestParam String customer, @RequestParam String item) {
        return orderService.place(customer, item)
                .map(order -> ResponseEntity.ok(
                        "Order for " + order.item() + " costs " + order.price() + " EGP"))
                .orElseGet(() -> ResponseEntity.badRequest().body("Error: not on the menu"));
    }

    /**
     * GET /orders
     * Handy for showing that the order was really stored by this service.
     */
    @GetMapping("/orders")
    public List<Order> orders() {
        return orderService.all();
    }
}
