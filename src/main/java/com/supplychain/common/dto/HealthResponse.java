package com.supplychain.common.dto;

public record HealthResponse(
        String status,
        String database
) {}