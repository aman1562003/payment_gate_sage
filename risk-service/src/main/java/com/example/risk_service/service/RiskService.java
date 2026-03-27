package com.example.risk_service.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import com.example.risk_service.dto.RiskRequest;
import com.example.risk_service.dto.RiskResponse;

@Service
public class RiskService {
    
    public RiskResponse evalute(RiskRequest req) {
        BigDecimal limit = BigDecimal.valueOf(50000L);

        if(req.amount() == null || req.amount().compareTo(BigDecimal.ZERO) <=0 ){
            return new RiskResponse(false, "invalid amount");
        }

        if(req.amount().compareTo(limit) > 0){
            return new RiskResponse(false, "Amount exceeds risk threshold");
        }

        return new RiskResponse(true, null);
    }
}
