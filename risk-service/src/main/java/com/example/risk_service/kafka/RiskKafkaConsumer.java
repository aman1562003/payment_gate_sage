package com.example.risk_service.kafka;

import com.example.risk_service.dto.RiskRequest;
import com.example.risk_service.dto.RiskResponse;
import com.example.risk_service.service.RiskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RiskKafkaConsumer {

    private final RiskService riskService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final Set<String> processedTransactions =
            Collections.synchronizedSet(new HashSet<>());

    @KafkaListener(topics = "saga.transfer.command", groupId = "risk-group")
    public void handleCommand(TransferCommand command) {
        if (!"EVALUATE_RISK".equals(command.getCommandType())) return;

        String key = command.getTransactionId().toString();
        if (processedTransactions.contains(key)) {
            log.warn("Skipping duplicate risk evaluation: {}", key);
            return;
        }
        processedTransactions.add(key);

        log.info("Risk evaluating saga {}", command.getTransactionId());

        RiskRequest req = new RiskRequest(
                command.getTransactionId(),
                UUID.fromString(command.getFromAccountId()),
                UUID.fromString(command.getToAccountId()),
                command.getAmount(),
                null
        );

        RiskResponse resp = riskService.evalute(req);

        TransferReply reply = TransferReply.builder()
                .transactionId(command.getTransactionId())
                .fromAccountId(command.getFromAccountId())
                .toAccountId(command.getToAccountId())
                .amount(command.getAmount())
                .failLedger(command.isFailLedger())
                .replyType(resp.approved() ? "RISK_APPROVED" : "RISK_REJECTED")
                .errorMessage(resp.reason())
                .build();

        kafkaTemplate.send("saga.risk.reply",
                command.getTransactionId().toString(), reply);

        log.info("Risk reply sent for saga {}: {}",
                command.getTransactionId(), reply.getReplyType());
    }
}