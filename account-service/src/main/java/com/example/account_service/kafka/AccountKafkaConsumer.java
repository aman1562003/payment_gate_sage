package com.example.account_service.kafka;

import com.example.account_service.model.ProcessedEvent;
import com.example.account_service.repository.ProcessedEventRepository;
import com.example.account_service.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountKafkaConsumer {

    private final AccountService accountService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ProcessedEventRepository processedEventRepo;

    // private final Set<String> processedTransactions =docker compose logs
    // account-service | tail -50
    // java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    @KafkaListener(topics = "saga.transfer.command", groupId = "account-group")
    public void handleCommand(TransferCommand command) {

        String key = command.getTransactionId() + "-" + command.getCommandType();

        // ✅ CHECK DB (idempotency)
        if (processedEventRepo.existsById(key)) {
            log.warn("Duplicate event detected, skipping: {}", key);
            return;
        }
        if (!"DEBIT".equals(command.getCommandType()) &&
                !"CREDIT".equals(command.getCommandType()) &&
                !"COMPENSATE".equals(command.getCommandType())) {

            log.info("Ignoring command: {}", command.getCommandType());
            return;
        }

        try {
            switch (command.getCommandType()) {
                case "DEBIT" -> handleDebit(command, key);
                case "CREDIT" -> handleCredit(command, key);
                case "COMPENSATE" -> handleCompensate(command, key);
                default -> log.debug("Ignoring command: {}", command.getCommandType());
            }
        } catch (Exception e) {
            log.error("Error processing command {}: {}", key, e.getMessage());
        }
    }

    // ✅ DEBIT (ONLY subtract)
    private void handleDebit(TransferCommand command, String key) {

        log.info("Account DEBIT saga {}", command.getTransactionId());

        try {
            accountService.debit(
                    UUID.fromString(command.getFromAccountId()),
                    command.getAmount());

            // ✅ Save idempotency record
            processedEventRepo.save(new ProcessedEvent(key, "SUCCESS"));

            TransferReply reply = TransferReply.builder()
                    .transactionId(command.getTransactionId())
                    .replyType("DEBIT_SUCCESS")
                    .fromAccountId(command.getFromAccountId())
                    .toAccountId(command.getToAccountId())
                    .amount(command.getAmount())
                    .failLedger(command.isFailLedger())
                    .build();

            kafkaTemplate.send("saga.account.debit.reply",
                    command.getTransactionId().toString(), reply);

        } catch (Exception e) {

            processedEventRepo.save(new ProcessedEvent(key, "FAILED"));

            throw e;
        }
    }

    // ✅ CREDIT (ONLY add)
    private void handleCredit(TransferCommand command, String key) {

        log.info("Account CREDIT saga {}", command.getTransactionId());

        try {
            accountService.addMoneyByAccountId(
                    UUID.fromString(command.getToAccountId()),
                    command.getAmount());

            processedEventRepo.save(new ProcessedEvent(key, "SUCCESS"));

            TransferReply reply = TransferReply.builder()
                    .transactionId(command.getTransactionId())
                    .replyType("CREDIT_SUCCESS")
                    .fromAccountId(command.getFromAccountId())
                    .toAccountId(command.getToAccountId())
                    .amount(command.getAmount())
                    .failLedger(command.isFailLedger())
                    .build();

            kafkaTemplate.send("saga.account.credit.reply",
                    command.getTransactionId().toString(), reply);

        } catch (Exception e) {

            processedEventRepo.save(new ProcessedEvent(key, "FAILED"));

            throw e;
        }
    }

    // ✅ COMPENSATE (reverse debit)
    private void handleCompensate(TransferCommand command, String key) {

        log.info("Account COMPENSATE saga {}", command.getTransactionId());

        try {
            accountService.addMoneyByAccountId(
                    UUID.fromString(command.getFromAccountId()),
                    command.getAmount());

            processedEventRepo.save(new ProcessedEvent(key, "SUCCESS"));

            TransferReply reply = TransferReply.builder()
                    .transactionId(command.getTransactionId())
                    .replyType("COMPENSATE_SUCCESS")
                    .fromAccountId(command.getFromAccountId())
                    .toAccountId(command.getToAccountId())
                    .amount(command.getAmount())
                    .failLedger(command.isFailLedger())
                    .build();

            kafkaTemplate.send("saga.compensate.reply",
                    command.getTransactionId().toString(), reply);

        } catch (Exception e) {

            processedEventRepo.save(new ProcessedEvent(key, "FAILED"));

            throw e;
        }
    }
}