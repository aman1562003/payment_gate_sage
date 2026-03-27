package com.example.orchestrator_service.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferCommand {
    private UUID transactionId;
    private String commandType;
    private String fromPhone;
    private String toPhone;
    private String fromAccountId;
    private String toAccountId;
    private BigDecimal amount;
    private String currency;
    private boolean failLedger; // ← add this to propagate test failure flag
}