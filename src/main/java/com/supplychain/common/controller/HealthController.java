package com.supplychain.common.controller;

import com.supplychain.common.dto.HealthResponse;
import com.supplychain.common.mapper.HealthMapper;
import com.supplychain.common.service.HealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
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


    @GetMapping("/health")
    public HealthResponse health() {

        boolean databaseHealthy =
                healthService.isDatabaseHealthy();

        return healthMapper.toResponse(databaseHealthy);
    }
}