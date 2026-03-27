package com.example.risk_service.dto;


public record RiskResponse(
    boolean approved,
    String reason
) {}
