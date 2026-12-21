package com.breezystall.health.mapper;

import com.breezystall.health.dto.res.HealthResponse;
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