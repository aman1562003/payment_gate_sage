package com.example.orchestrator_service.kafka;

public class KafkaTopics {
    public static final String TRANSFER_COMMAND  = "saga.transfer.command";
    public static final String RISK_REPLY        = "saga.risk.reply";
    public static final String ACCOUNT_DEBIT_REPLY  = "saga.account.debit.reply";
    public static final String ACCOUNT_CREDIT_REPLY = "saga.account.credit.reply";
    public static final String LEDGER_REPLY      = "saga.ledger.reply";
    public static final String COMPENSATE_REPLY  = "saga.compensate.reply";
}