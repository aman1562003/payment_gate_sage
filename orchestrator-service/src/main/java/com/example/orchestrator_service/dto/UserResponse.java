package com.example.orchestrator_service.dto;

import java.util.UUID;

public record UserResponse(
    UUID userId,
    String phone,
    String email
) {}
