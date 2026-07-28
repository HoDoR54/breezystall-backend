package com.supplychain.health.mapper;

import com.supplychain.health.dto.res.HealthResponse;
import org.springframework.stereotype.Component;

@Component
public class HealthMapper {


    public HealthResponse toResponse(boolean databaseHealthy) {

        String databaseStatus = databaseHealthy
                ? "UP"
                : "DOWN";

        return new HealthResponse(
                databaseStatus,
                databaseStatus
        );
    }
}