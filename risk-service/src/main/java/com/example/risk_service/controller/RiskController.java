package com.example.risk_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.risk_service.dto.RiskRequest;
import com.example.risk_service.dto.RiskResponse;
import com.example.risk_service.service.RiskService;

@RestController
@RequestMapping("/risk")
public class RiskController {
    
    private final RiskService rs;

    public RiskController(RiskService riskService) {
        this.rs = riskService;
    }

    @PostMapping("/evaluate")
    public ResponseEntity<RiskResponse> evaluate(@RequestBody RiskRequest req) {
        RiskResponse resp = rs.evalute(req);
        return resp.approved() ? ResponseEntity.ok(resp) : ResponseEntity.status(422).body(resp);
    }
}
