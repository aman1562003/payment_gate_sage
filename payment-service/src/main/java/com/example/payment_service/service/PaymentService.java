package com.example.payment_service.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import com.example.payment_service.dto.ExecuteRequest;
import com.example.payment_service.dto.ReverseRequest;
import com.example.payment_service.model.Payment;
import com.example.payment_service.repository.PaymentRepository;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final WebClient accountclient;

    public PaymentService(PaymentRepository paymentRepository, WebClient accountclient) {
        this.paymentRepository = paymentRepository;
        this.accountclient = accountclient;
    }

    @Transactional
    public synchronized void executePayment(ExecuteRequest request) {
        Optional<Payment> existing = paymentRepository.findByTransactionId(request.transactionId());
        if (existing.isPresent()) {
            Payment p = existing.get();
            if ("EXECUTED".equals(p.getStatus())) {
                // already executed -> idempotent success
                return;
            } else if ("PENDING".equals(p.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment pending");
            }
        }

        Payment payment = Payment.builder()
                .transactionId(request.transactionId())
                .fromAccountId(request.fromAccountId())
                .toAccountId(request.toAccountId())
                .amount(request.amount())
                .currency(request.currency())
                .status("PENDING")
                .idempotencyKey(request.idempotencyKey())
                .build();
        paymentRepository.save(payment);

        var transferBody = new TransferBody(
                request.fromAccountId(),
                request.toAccountId(),
                request.amount()
        );

        try {
            accountclient.post()
                    .uri("/accounts/transfer")
                    .bodyValue(transferBody)
                    .retrieve()
                    .toBodilessEntity()
                    .block();

            payment.setStatus("EXECUTED");
            paymentRepository.save(payment);
        } catch (Exception e) {
            payment.setStatus("FAILED");
            paymentRepository.save(payment);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account Service transfer failed: " + e.getMessage(),e);
        }
    }

    @Transactional
    public synchronized void reversePayment(ReverseRequest request) {
        Payment payment = paymentRepository.findByTransactionId(request.transactionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        if ("REVERSED".equals(payment.getStatus())) {
            // already reversed -> idempotent return
            return;
        }

        if (!"EXECUTED".equals(payment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment not executed or already failed");
        }

        // To reverse, transfer back: from = original toAccountId, to = original fromAccountId
        var transferBack = new TransferBody(payment.getToAccountId(), payment.getFromAccountId(), payment.getAmount());

        try {
            accountclient.post()
                    .uri("/accounts/transfer")
                    .bodyValue(transferBack)
                    .retrieve()
                    .toBodilessEntity()
                    .block();

            payment.setStatus("REVERSED");
            paymentRepository.save(payment);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to reverse payment: " + ex.getMessage(), ex);
        }
    }

    // simple inner class to match account-service transfer DTO
    private record TransferBody(UUID fromAccountId, UUID toAccountId, BigDecimal amount) {}

}

