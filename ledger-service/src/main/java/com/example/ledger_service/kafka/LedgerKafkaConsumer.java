package com.example.ledger_service.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class LedgerKafkaConsumer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final Set<String> processedTransactions =
            Collections.synchronizedSet(new HashSet<>());

    @KafkaListener(topics = "saga.transfer.command", groupId = "ledger-group")
    public void handleCommand(TransferCommand command) {

        if (!"RECORD_LEDGER".equals(command.getCommandType())) return;

        // ✅ Better idempotency key
        String key = command.getTransactionId() + "-" + command.getCommandType();

        if (processedTransactions.contains(key)) {
            log.warn("Skipping duplicate ledger entry: {}", key);
            return;
        }
        processedTransactions.add(key);

        // ✅ Debug log (VERY IMPORTANT)
        log.info("Ledger received failLedger flag: {}", command.isFailLedger());

        log.info("Ledger recording saga {}", command.getTransactionId());

        TransferReply reply;

        try {
            // ✅ Force failure for testing compensation
            if (command.isFailLedger()) {
                throw new RuntimeException("Forced ledger failure via failLedger flag");
            }

            if (command.getAmount() == null ||
                    command.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Invalid amount for ledger entry");
            }

            log.info("Ledger recorded: tx={} from={} to={} amount={}",
                    command.getTransactionId(),
                    command.getFromAccountId(),
                    command.getToAccountId(),
                    command.getAmount());

            // ✅ SUCCESS reply (propagate flag)
            reply = TransferReply.builder()
                    .transactionId(command.getTransactionId())
                    .replyType("LEDGER_SUCCESS")
                    .fromAccountId(command.getFromAccountId())
                    .toAccountId(command.getToAccountId())
                    .amount(command.getAmount())
                    .failLedger(command.isFailLedger())   // 🔥 IMPORTANT
                    .build();

        } catch (Exception e) {

            log.error("Ledger failed for saga {}: {}",
                    command.getTransactionId(), e.getMessage());

            // ✅ FAILURE reply (propagate flag)
            reply = TransferReply.builder()
                    .transactionId(command.getTransactionId())
                    .replyType("LEDGER_FAILED")
                    .errorMessage(e.getMessage())
                    .fromAccountId(command.getFromAccountId())
                    .toAccountId(command.getToAccountId())
                    .amount(command.getAmount())
                    .failLedger(command.isFailLedger())   // 🔥 IMPORTANT
                    .build();
        }

        kafkaTemplate.send(
                "saga.ledger.reply",
                command.getTransactionId().toString(),
                reply
        );
    }
}