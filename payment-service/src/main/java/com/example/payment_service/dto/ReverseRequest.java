package com.example.payment_service.dto;

import java.util.UUID;

public record ReverseRequest (
    UUID transactionId,
        String reason,
        String idempotencyKey
){}
