package com.example.orchestrator_service.saga;

import com.example.orchestrator_service.dto.AccountResponse;
import com.example.orchestrator_service.dto.TransferRequest;
import com.example.orchestrator_service.dto.UserResponse;
import com.example.orchestrator_service.kafka.KafkaTopics;
import com.example.orchestrator_service.kafka.TransferCommand;
import com.example.orchestrator_service.kafka.TransferReply;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SagaOrchestrator {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SagaRepository sagaRepository;
    private final WebClient userWebClient;
    private final WebClient accountWebClient;

    // ── Idempotency guards ──
    private final Set<String> processedReplies =
            Collections.synchronizedSet(new HashSet<>());

    // ── Called by PaymentController ──
    public UUID startSaga(TransferRequest req, Boolean failLedger) {
        UUID txId = UUID.randomUUID();

        SagaInstance saga = SagaInstance.builder()
                .transactionId(txId)
                .status(SagaStatus.STARTED)
                .currentStep(SagaStep.RISK)
                .requestPayload(req.toString())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        sagaRepository.save(saga);

        try {
            UserResponse fromUser = userWebClient.get()
                    .uri("/users/phone/" + req.fromPhone())
                    .retrieve()
                    .bodyToMono(UserResponse.class)
                    .block();

            AccountResponse fromAccount = accountWebClient.get()
                    .uri("/accounts/user/" + fromUser.userId())
                    .retrieve()
                    .bodyToMono(AccountResponse.class)
                    .block();

            UserResponse toUser = userWebClient.get()
                    .uri("/users/phone/" + req.toPhone())
                    .retrieve()
                    .bodyToMono(UserResponse.class)
                    .block();

            AccountResponse toAccount = accountWebClient.get()
                    .uri("/accounts/user/" + toUser.userId())
                    .retrieve()
                    .bodyToMono(AccountResponse.class)
                    .block();

            // Balance check
            if (fromAccount.balance() != null && req.amount() != null &&
                    fromAccount.balance().compareTo(req.amount()) < 0) {
                saga.setStatus(SagaStatus.FAILED);
                saga.setErrorMessage("Insufficient balance. Available: "
                        + fromAccount.balance() + ", Required: " + req.amount());
                sagaRepository.save(saga);
                return txId;
            }

            // Publish EVALUATE_RISK
            TransferCommand command = TransferCommand.builder()
                    .transactionId(txId)
                    .commandType("EVALUATE_RISK")
                    .fromPhone(req.fromPhone())
                    .toPhone(req.toPhone())
                    .fromAccountId(fromAccount.id().toString())
                    .toAccountId(toAccount.id().toString())
                    .amount(req.amount())
                    .currency(req.currency())
                    .failLedger(Boolean.TRUE.equals(failLedger))
                    .build();

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND, txId.toString(), command);
            log.info("Saga {} started → EVALUATE_RISK published", txId);

        } catch (Exception e) {
            saga.setStatus(SagaStatus.FAILED);
            saga.setErrorMessage("Lookup failed: " + e.getMessage());
            sagaRepository.save(saga);
            log.error("Saga {} failed at lookup: {}", txId, e.getMessage());
        }

        return txId;
    }

    // ── Risk reply ──
    @KafkaListener(topics = KafkaTopics.RISK_REPLY, groupId = "orchestrator-group")
    public void handleRiskReply(TransferReply reply) {
        String key = reply.getTransactionId() + "-RISK";
        if (processedReplies.contains(key)) {
            log.warn("Skipping duplicate risk reply: {}", key);
            return;
        }
        processedReplies.add(key);

        log.info("Saga {} ← RISK reply: {}", reply.getTransactionId(), reply.getReplyType());
        SagaInstance saga = findSaga(reply.getTransactionId());

        if ("RISK_APPROVED".equals(reply.getReplyType())) {
            saga.setCurrentStep(SagaStep.PAYMENT);
            sagaRepository.save(saga);

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND,
                    reply.getTransactionId().toString(),
                    TransferCommand.builder()
                            .transactionId(reply.getTransactionId())
                            .commandType("DEBIT")
                            .fromAccountId(reply.getFromAccountId())
                            .toAccountId(reply.getToAccountId())
                            .amount(reply.getAmount())
                            .currency("INR")
                            .failLedger(reply.isFailLedger())
                            .build());
            log.info("Saga {} → DEBIT published", reply.getTransactionId());
        } else {
            failSaga(saga, reply.getErrorMessage());
        }
    }

    // ── Debit reply ──
    @KafkaListener(topics = KafkaTopics.ACCOUNT_DEBIT_REPLY, groupId = "orchestrator-group")
    public void handleDebitReply(TransferReply reply) {
        String key = reply.getTransactionId() + "-DEBIT";
        if (processedReplies.contains(key)) {
            log.warn("Skipping duplicate debit reply: {}", key);
            return;
        }
        processedReplies.add(key);

        log.info("Saga {} ← DEBIT reply: {}", reply.getTransactionId(), reply.getReplyType());
        SagaInstance saga = findSaga(reply.getTransactionId());

        if ("DEBIT_SUCCESS".equals(reply.getReplyType())) {
            saga.setStatus(SagaStatus.PAYMENT_DONE);
            saga.setCurrentStep(SagaStep.LEDGER);
            sagaRepository.save(saga);

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND,
                    reply.getTransactionId().toString(),
                    TransferCommand.builder()
                            .transactionId(reply.getTransactionId())
                            .commandType("RECORD_LEDGER")
                            .fromAccountId(reply.getFromAccountId())
                            .toAccountId(reply.getToAccountId())
                            .amount(reply.getAmount())
                            .currency("INR")
                            .failLedger(reply.isFailLedger())
                            .build());
            log.info("Saga {} → RECORD_LEDGER published", reply.getTransactionId());
        } else {
            failSaga(saga, reply.getErrorMessage());
        }
    }

    // ── Ledger reply ──
    @KafkaListener(topics = KafkaTopics.LEDGER_REPLY, groupId = "orchestrator-group")
    public void handleLedgerReply(TransferReply reply) {
        String key = reply.getTransactionId() + "-LEDGER";
        if (processedReplies.contains(key)) {
            log.warn("Skipping duplicate ledger reply: {}", key);
            return;
        }
        processedReplies.add(key);

        log.info("Saga {} ← LEDGER reply: {}", reply.getTransactionId(), reply.getReplyType());
        SagaInstance saga = findSaga(reply.getTransactionId());

        if ("LEDGER_SUCCESS".equals(reply.getReplyType())) {
            saga.setStatus(SagaStatus.LEDGER_DONE);
            sagaRepository.save(saga);

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND,
                    reply.getTransactionId().toString(),
                    TransferCommand.builder()
                            .transactionId(reply.getTransactionId())
                            .commandType("CREDIT")
                            .fromAccountId(reply.getFromAccountId())
                            .toAccountId(reply.getToAccountId())
                            .amount(reply.getAmount())
                            .currency("INR")
                            .build());
            log.info("Saga {} → CREDIT published", reply.getTransactionId());
        } else {
            saga.setStatus(SagaStatus.COMPENSATING);
            saga.setCurrentStep(SagaStep.COMPENSATION);
            sagaRepository.save(saga);

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND,
                    reply.getTransactionId().toString(),
                    TransferCommand.builder()
                            .transactionId(reply.getTransactionId())
                            .commandType("COMPENSATE")
                            .fromAccountId(reply.getFromAccountId())
                            .toAccountId(reply.getToAccountId())
                            .amount(reply.getAmount())
                            .build());
            log.info("Saga {} → COMPENSATE published", reply.getTransactionId());
        }
    }

    // ── Credit reply ──
    @KafkaListener(topics = KafkaTopics.ACCOUNT_CREDIT_REPLY, groupId = "orchestrator-group")
    public void handleCreditReply(TransferReply reply) {
        String key = reply.getTransactionId() + "-CREDIT";
        if (processedReplies.contains(key)) {
            log.warn("Skipping duplicate credit reply: {}", key);
            return;
        }
        processedReplies.add(key);

        log.info("Saga {} ← CREDIT reply: {}", reply.getTransactionId(), reply.getReplyType());
        SagaInstance saga = findSaga(reply.getTransactionId());

        if ("CREDIT_SUCCESS".equals(reply.getReplyType())) {
            saga.setStatus(SagaStatus.COMPLETED);
            sagaRepository.save(saga);
            log.info("Saga {} ✅ COMPLETED", reply.getTransactionId());
        } else {
            saga.setStatus(SagaStatus.COMPENSATING);
            saga.setCurrentStep(SagaStep.COMPENSATION);
            sagaRepository.save(saga);

            kafkaTemplate.send(KafkaTopics.TRANSFER_COMMAND,
                    reply.getTransactionId().toString(),
                    TransferCommand.builder()
                            .transactionId(reply.getTransactionId())
                            .commandType("COMPENSATE")
                            .fromAccountId(reply.getFromAccountId())
                            .toAccountId(reply.getToAccountId())
                            .amount(reply.getAmount())
                            .build());
        }
    }

    // ── Compensate reply ──
    @KafkaListener(topics = KafkaTopics.COMPENSATE_REPLY, groupId = "orchestrator-group")
    public void handleCompensateReply(TransferReply reply) {
        String key = reply.getTransactionId() + "-COMPENSATE";
        if (processedReplies.contains(key)) {
            log.warn("Skipping duplicate compensate reply: {}", key);
            return;
        }
        processedReplies.add(key);

        log.info("Saga {} ← COMPENSATE reply", reply.getTransactionId());
        SagaInstance saga = findSaga(reply.getTransactionId());
        saga.setStatus(SagaStatus.COMPENSATED);
        sagaRepository.save(saga);
        log.info("Saga {} 🔄 COMPENSATED", reply.getTransactionId());
    }

    // ── Helpers ──
    private SagaInstance findSaga(UUID txId) {
        return sagaRepository.findById(txId)
                .orElseThrow(() -> new RuntimeException("Saga not found: " + txId));
    }

    private void failSaga(SagaInstance saga, String errorMessage) {
        saga.setStatus(SagaStatus.FAILED);
        saga.setErrorMessage(errorMessage);
        sagaRepository.save(saga);
        log.info("Saga {} ❌ FAILED: {}", saga.getTransactionId(), errorMessage);
    }
}