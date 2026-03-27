package com.example.orchestrator_service.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import com.example.orchestrator_service.dto.UserResponse;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final WebClient accountWebClient;
    private final WebClient userWebClient;

    public AccountController(WebClient accountWebClient, WebClient userWebClient) {
        this.accountWebClient = accountWebClient;
        this.userWebClient = userWebClient;
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createAccount(@RequestBody Object request) {

        return accountWebClient.post()
                .uri("/accounts/create")
                .bodyValue(request)
                .retrieve()
                .toEntity(Object.class)
                .block();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getAccount(@PathVariable String id) {

        return accountWebClient.get()
                .uri("/accounts/" + id)
                .retrieve()
                .toEntity(Object.class)
                .block();
    }

    @PostMapping("/add-money")
    public ResponseEntity<Object> addMoney(@RequestBody Map<String, Object> req) {

        String phone = (String) req.get("phone");
        BigDecimal amount = new BigDecimal(req.get("amount").toString());

        UserResponse user = userWebClient.get()
                .uri("/users/phone/" + phone)
                .retrieve()
                .bodyToMono(UserResponse.class)
                .block();

        Map<String, Object> body = Map.of(
                "userId", user.userId(),
                "amount", amount);

        return accountWebClient.post()
                .uri("/accounts/add-money")
                .bodyValue(body)
                .retrieve()
                .toEntity(Object.class)
                .block();
    }

    @GetMapping("/phoneid/{phone}")
    public ResponseEntity<Object> getAccountByPhone(@PathVariable String phone) {
        // Step 1: Get userId from user-service
        UserResponse user = userWebClient.get()
                .uri("/users/phone/" + phone)
                .retrieve()
                .bodyToMono(UserResponse.class)
                .block();

        // Step 2: Use userId to fetch account
        return accountWebClient.get()
                .uri("/accounts/user/" + user.userId())
                .retrieve()
                .toEntity(Object.class)
                .block();
    }

}