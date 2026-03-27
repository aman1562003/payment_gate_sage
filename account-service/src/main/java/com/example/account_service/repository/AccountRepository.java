package com.example.account_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.account_service.model.Account;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByUserId(UUID userId);
}
