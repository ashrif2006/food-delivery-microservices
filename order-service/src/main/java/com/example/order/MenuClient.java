package com.example.order;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * The only place where order-service talks to menu-service.
 * Prices are never stored here: they are always asked for, so the Restaurant team
 * can change a price and the Orders team does not have to redeploy anything.
 */
@Component
public class MenuClient {

    private final RestClient menuRestClient;

    public MenuClient(RestClient menuRestClient) {
        this.menuRestClient = menuRestClient;
    }

    /**
     * @return the price, or an empty Optional when menu-service answers 404
     *         (meaning the item is not on the menu).
     */
    public Optional<Double> priceOf(String item) {
        try {
            Double price = menuRestClient.get()
                    .uri("/menu/price?item={item}", item)
                    .retrieve()
                    .body(Double.class);
            return Optional.ofNullable(price);
        } catch (RestClientResponseException e) {
            // 4xx from menu-service: the item is not on the menu.
            return Optional.empty();
        }
    }
}
