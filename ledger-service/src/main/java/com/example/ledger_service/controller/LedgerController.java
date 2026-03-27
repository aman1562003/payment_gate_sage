package com.example.ledger_service.controller;

import com.example.ledger_service.dto.LedgerEntry;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/ledger")
public class LedgerController {

    @Value("${ledger.force-fail:false}")
    private boolean forceFail;

    /**
     * POST /ledger/entries
     *
     * Behavior:
     * - If application.yml ledger.force-fail = true => always 500
     * - If header X-FAIL: true => return 500 (overrides)
     * - If amount < 0 => 422
     * - Otherwise returns 200 OK
     */
    @PostMapping("/entries")
    public ResponseEntity<String> createEntry(@RequestBody LedgerEntry entry,
                                              @RequestHeader(value = "X-FAIL", required = false) String xfail,
                                              HttpServletRequest req) {

        // 1) header override
        if (xfail != null && xfail.equalsIgnoreCase("true")) {
            return ResponseEntity.status(500).body("Forced failure via X-FAIL header");
        }

        // 2) env toggle
        if (forceFail) {
            return ResponseEntity.status(500).body("Forced failure via ledger.force-fail");
        }

        // 3) simple validation example
        if (entry.amount() == null || entry.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.unprocessableEntity().body("Invalid amount for ledger entry");
        }

        // 4) success path (in real service you'd persist to DB)
        // log to console for visibility
        System.out.printf("Ledger recorded: tx=%s from=%s to=%s amount=%s %n",
                entry.transactionId(), entry.fromAccountId(), entry.toAccountId(), entry.amount());

        return ResponseEntity.ok("Ledger entry recorded");
    }
}
