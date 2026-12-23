package com.breezystall.platform.dashboard.controller;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse;
import com.breezystall.platform.dashboard.service.DashboardService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/dashboard")
@RequiredArgsConstructor
@Tag(
        name = "Dashboard",
        description = "Aggregated summary for the platform admin dashboard"
)
public class DashboardController {

    private final DashboardService dashboardService;


    @RequirePermission(PlatformPermissions.DASHBOARD_READ)
    @Operation(
            summary = "dashboard summary",
            description = "returns headline counts, attention items, and recent tenants for the admin dashboard."
    )
    @GetMapping("/summary")
    public DashboardSummaryResponse summary() {
        return dashboardService.summary();
    }
}
