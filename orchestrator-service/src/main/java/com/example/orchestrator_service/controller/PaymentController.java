package com.example.orchestrator_service.controller;

import com.example.orchestrator_service.dto.TransferRequest;
import com.example.orchestrator_service.dto.TransferResponse;
import com.example.orchestrator_service.saga.SagaOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final SagaOrchestrator sagaOrchestrator;
    private final WebClient accountWebClient; // keep for /accounts/create

    // ── Main transfer endpoint — now async via Kafka ──
    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(
            @RequestBody TransferRequest req,
            @RequestParam(value = "failLedger", required = false) Boolean failLedger) {

        UUID txId = sagaOrchestrator.startSaga(req, failLedger);

        return ResponseEntity.accepted()
                .body(new TransferResponse("INITIATED",
                        "Transfer initiated. Track with ID: " + txId));
    }

    // ── Keep this as-is, still uses HTTP ──
    @PostMapping("/accounts/create")
    public Mono<ResponseEntity<Object>> createAccount(@RequestBody Object req) {
        return accountWebClient.post()
                .uri("/accounts/create")
                .bodyValue(req)
                .retrieve()
                .toEntity(Object.class);
    }
}