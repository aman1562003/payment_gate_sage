package com.example.orchestrator_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(
    UUID id,
    UUID userId,
    BigDecimal balance,
    String currency
) {}