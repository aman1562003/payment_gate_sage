package com.example.account_service.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedEvent {

    @Id
    private String id; // transactionId + step (DEBIT/CREDIT)

    private String status; // SUCCESS / FAILED
}