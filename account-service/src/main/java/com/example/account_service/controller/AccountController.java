package com.example.account_service.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.account_service.dto.AddMoneyRequest;
import com.example.account_service.dto.CreateAccountRequest;
import com.example.account_service.dto.TransferRequest;
import com.example.account_service.model.Account;
import com.example.account_service.service.AccountService;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService accountService) {
        this.service = accountService;
    }

    @PostMapping("/create")
    public ResponseEntity<Account> create(@RequestBody CreateAccountRequest req) {
        Account saved = service.createAccount(req.userId(), req.initialBalance(), req.currency());
        return ResponseEntity
                .created(URI.create("/accounts/created/" + saved.getId()))
                .body(saved);
    }

    @GetMapping("/{id}")
    public Account get(@PathVariable UUID id) {
        return service.getAccount(id);
    }

    @PostMapping("/transfer")
    public ResponseEntity<String> transfer(@RequestBody TransferRequest req) {
        service.transfer(req.fromAccountId(), req.toAccountId(), req.amount());
        return ResponseEntity.ok("Transfer successful");
    }

    @GetMapping("/user/{userId}")
    public Account getByUserId(@PathVariable UUID userId) {
        return service.getByUserId(userId);
    }

    @PostMapping("/add-money")
    public Account addMoney(@RequestBody Map<String, Object> req) {
        UUID userId = UUID.fromString((String) req.get("userId"));
        BigDecimal amount = new BigDecimal(req.get("amount").toString());
        return service.addMoney(userId, amount);
    }

}
