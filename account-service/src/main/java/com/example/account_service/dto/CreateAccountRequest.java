package com.example.account_service.dto;

import java.util.UUID;
import java.math.BigDecimal;

public record CreateAccountRequest(
    UUID userId,
    BigDecimal initialBalance,
    String currency
) {}
    

