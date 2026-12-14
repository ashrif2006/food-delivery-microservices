package com.example.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    /**
     * One HTTP client for talking to menu-service. The base URL comes from
     * application.properties (menu-service.url), so the address is configuration,
     * not something baked into the code.
     */
    @Bean
    RestClient menuRestClient(@Value("${menu-service.url}") String menuServiceUrl) {
        return RestClient.builder().baseUrl(menuServiceUrl).build();
    }
}
