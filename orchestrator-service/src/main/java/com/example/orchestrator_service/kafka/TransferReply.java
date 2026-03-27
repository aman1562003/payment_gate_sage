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
public class TransferReply {
    private UUID transactionId;
    private String replyType;
    private String fromAccountId;
    private String toAccountId;
    private BigDecimal amount;      // ← add
    private boolean failLedger;     // ← add
    private String errorMessage;
}