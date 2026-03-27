package com.example.orchestrator_service.dto;


public record RiskResponse (
    boolean approved,
    String reason
){}
