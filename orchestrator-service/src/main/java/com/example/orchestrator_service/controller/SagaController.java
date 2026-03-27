package com.example.orchestrator_service.controller;

import com.example.orchestrator_service.dto.UserResponse;
import com.example.orchestrator_service.saga.SagaInstance;
import com.example.orchestrator_service.saga.SagaRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sagas")
public class SagaController {

    private final SagaRepository sagaRepository;
    private final WebClient userWebClient;

    public SagaController(SagaRepository sagaRepository, WebClient userWebClient) {
        this.sagaRepository = sagaRepository;
        this.userWebClient = userWebClient;
    }

    // ✅ Get all sagas
    @GetMapping
    public List<SagaInstance> getAllSagas() {
        return sagaRepository.findAll();
    }

    // ✅ Get saga by transactionId
    @GetMapping("/{id}")
    public SagaInstance getSaga(@PathVariable UUID id) {
        return sagaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Saga not found"));
    }

    @GetMapping("/details-by/{phone}")
    public List<SagaInstance> getSagasByPhone(@PathVariable String phone) {
        return sagaRepository.findAll()
                .stream()
                .filter(saga -> saga.getRequestPayload() != null &&
                        saga.getRequestPayload().contains(phone))
                .collect(java.util.stream.Collectors.toList());
    }
}