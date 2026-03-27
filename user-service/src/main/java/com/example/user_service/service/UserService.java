package com.example.user_service.service;

import com.example.user_service.model.User;
import com.example.user_service.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository repo;
    private final WebClient accountWebClient;

    public UserService(UserRepository repo, WebClient accountWebClient) {
        this.repo = repo;
        this.accountWebClient = accountWebClient;
    }

    // public User create(String phone, String email) {

    // User user = User.builder()
    // .userId(UUID.randomUUID())
    // .phone(phone)
    // .email(email)
    // .build();

    // return repo.save(user);
    // }

    public User create(String phone, String email) {

        User user = User.builder()
                .userId(UUID.randomUUID())
                .phone(phone)
                .email(email)
                .build();

        User saved = repo.save(user);

        // 🔥 AUTO CREATE ACCOUNT
        accountWebClient.post()
                .uri("/accounts/create")
                .bodyValue(Map.of(
                        "userId", saved.getUserId(),
                        "initialBalance", 0,
                        "currency", "INR"))
                .retrieve()
                .toBodilessEntity()
                .subscribe(); // async

        return saved;
    }

    public User getByPhone(String phone) {
        return repo.findByPhone(phone)
                .orElseThrow(() -> new UserNotFoundException(phone));
    }

    @ResponseStatus(HttpStatus.NOT_FOUND) // ← this tells Spring to return 404
    public class UserNotFoundException extends RuntimeException {
        public UserNotFoundException(String phone) {
            super("User not found with phone: " + phone);
        }
    }
}