package com.example.payment_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ExecuteRequest (
    UUID transactionId,
    UUID fromAccountId,
    UUID toAccountId,
    BigDecimal amount,
    String currency,
    String idempotencyKey
)
{}
