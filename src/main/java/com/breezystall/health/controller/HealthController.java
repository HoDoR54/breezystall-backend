package com.breezystall.health.controller;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.health.dto.res.HealthResponse;
import com.breezystall.health.mapper.HealthMapper;
import com.breezystall.health.service.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/health")
@Tag(name = "Health", description = "Health check endpoints")
public class HealthController {

    private final HealthService healthService;
    private final HealthMapper healthMapper;


    public HealthController(
            HealthService healthService,
            HealthMapper healthMapper
    ) {
        this.healthService = healthService;
        this.healthMapper = healthMapper;
    }

    @Operation(
            summary = "get health status",
            description = "returns the health status of the backend."
    )
    @GetMapping
    public HealthResponse health() {

        boolean databaseHealthy =
                healthService.isDatabaseHealthy();

        return healthMapper.toResponse(databaseHealthy);
    }
}