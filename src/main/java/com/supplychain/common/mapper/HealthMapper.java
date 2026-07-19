package com.supplychain.common.mapper;

import com.supplychain.common.dto.HealthResponse;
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