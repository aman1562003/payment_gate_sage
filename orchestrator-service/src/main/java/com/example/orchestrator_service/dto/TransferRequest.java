package com.example.orchestrator_service.dto;

import java.math.BigDecimal;
public record TransferRequest (
    String fromPhone,
    String toPhone,
    BigDecimal amount,
    String currency
) {}