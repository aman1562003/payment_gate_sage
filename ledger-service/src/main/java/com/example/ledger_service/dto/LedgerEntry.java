package com.example.ledger_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record LedgerEntry(
        UUID transactionId,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        String currency
) {}

