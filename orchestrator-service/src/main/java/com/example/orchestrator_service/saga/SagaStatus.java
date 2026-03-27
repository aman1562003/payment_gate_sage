package com.example.orchestrator_service.saga;

public enum SagaStatus {
    STARTED,
    PAYMENT_DONE,
    LEDGER_DONE,
    COMPLETED,
    COMPENSATING,
    COMPENSATED,
    FAILED
}
