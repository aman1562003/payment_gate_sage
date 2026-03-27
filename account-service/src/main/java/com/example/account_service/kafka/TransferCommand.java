package com.example.account_service.kafka;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TransferCommand {
    private UUID transactionId;
    private String commandType;
    private String fromPhone;
    private String toPhone;
    private String fromAccountId;
    private String toAccountId;
    private BigDecimal amount;
    private String currency;
    private boolean failLedger;
}
