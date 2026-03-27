package com.example.account_service.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.account_service.model.Account;
import com.example.account_service.repository.AccountRepository;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class AccountService {

    private final AccountRepository repo;

    public AccountService(AccountRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Account createAccount(UUID userId, BigDecimal initialBalance, String currency) {

        Account acc = new Account();
        acc.setUserId(userId);
        acc.setBalance(initialBalance);
        acc.setLockedBalance(BigDecimal.ZERO);
        acc.setCurrency(currency);
        acc.setStatus("ACTIVE");
        return repo.save(acc);
    }

    public Account getAccount(UUID id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found: " + id));
    }

    // ✅ KEEP for REST usage (NOT for saga)
    @Transactional
    public void transfer(UUID fromid, UUID toid, BigDecimal amount) {
        if (fromid.equals(toid)) {
            throw new RuntimeException("Cannot transfer to the same account");
        }

        Account from = repo.findById(fromid)
                .orElseThrow(() -> new RuntimeException("Account not found: " + fromid));
        Account to = repo.findById(toid)
                .orElseThrow(() -> new RuntimeException("Account not found: " + toid));

        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new RuntimeException("Currency mismatch between accounts");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount must be positive");
        }

        if (from.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        repo.save(from);
        repo.save(to);
    }

    // ✅ NEW — used in Saga (DEBIT step)
    @Transactional
    public void debit(UUID accountId, BigDecimal amount) {

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount must be positive");
        }

        Account account = repo.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found: " + accountId));

        if (account.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        log.info("Debiting {} from account {}", amount, accountId);

        account.setBalance(account.getBalance().subtract(amount));
        repo.save(account);

        log.info("New balance after debit: {}", account.getBalance());
    }

    // ✅ CREDIT (Saga step)
    @Transactional
    public Account addMoneyByAccountId(UUID accountId, BigDecimal amount) {

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount must be positive");
        }

        Account account = repo.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found: " + accountId));

        log.info("Crediting {} to account {}", amount, accountId);

        account.setBalance(account.getBalance().add(amount));
        Account saved = repo.save(account);

        log.info("New balance after credit: {}", saved.getBalance());

        return saved;
    }

    public Account getByUserId(UUID userId) {
        return repo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Account not found"));
    }

    public Account addMoney(UUID userId, BigDecimal amount) {
        Account account = repo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        account.setBalance(account.getBalance().add(amount));
        return repo.save(account);
    }
}