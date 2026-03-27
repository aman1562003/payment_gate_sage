package com.example.orchestrator_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RiskRequest (
        UUID transactionId,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        String currency
 ) {}
