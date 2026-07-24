package com.supplychain.health.dto;

public record HealthResponse(
        String status,
        String database
) {}