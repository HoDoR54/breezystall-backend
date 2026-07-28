package com.supplychain.health.controller;

import com.supplychain.common.security.authorization.RequirePermission;
import com.supplychain.health.dto.res.HealthResponse;
import com.supplychain.health.mapper.HealthMapper;
import com.supplychain.health.service.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

    @RequirePermission(resource = "health", action = "check")
    @Operation(
            summary = "Get health status",
            description = "Returns the health status of the backend."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Success"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping
    public HealthResponse health() {

        boolean databaseHealthy =
                healthService.isDatabaseHealthy();

        return healthMapper.toResponse(databaseHealthy);
    }
}