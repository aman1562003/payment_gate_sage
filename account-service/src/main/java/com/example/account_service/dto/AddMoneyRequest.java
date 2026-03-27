package com.example.account_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AddMoneyRequest(
    UUID userId,
    BigDecimal amount
) {}
