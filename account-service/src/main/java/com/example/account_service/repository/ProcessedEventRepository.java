package com.example.account_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.account_service.model.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}