package com.example.account_service.kafka;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TransferReply {
    private UUID transactionId;
    private String replyType;
    private String fromAccountId;
    private String toAccountId;
    private BigDecimal amount;
    private boolean failLedger;
    private String errorMessage;
}