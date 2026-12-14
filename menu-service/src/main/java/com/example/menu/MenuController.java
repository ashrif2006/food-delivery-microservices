package com.example.menu;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /**
     * GET /menu/price?item=pizza
     * 200 with the price when the item is on the menu, 404 when it is not.
     * order-service calls this instead of keeping its own copy of the prices.
     */
    @GetMapping("/menu/price")
    public ResponseEntity<Double> price(@RequestParam String item) {
        return menuService.priceOf(item)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
