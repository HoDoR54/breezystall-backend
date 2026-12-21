package com.breezystall.platform.billing.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.SubscriptionCancelRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionStatusRequest;
import com.breezystall.platform.billing.dto.res.SubscriptionResponse;
import com.breezystall.platform.billing.service.SubscriptionService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Subscriptions",
        description = "Assign and manage tenant subscription plans"
)
public class SubscriptionController {

    private final SubscriptionService subscriptionService;


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_CREATE)
    @Operation(
            summary = "assign a plan to a tenant",
            description = "creates a subscription for the tenant. Tenants may hold at most "
                    + "one open subscription."
    )
    @Audit(
            action = "CREATE",
            resource = "SUBSCRIPTION",
            description = "Assign a subscription plan to a tenant",
            entityId = "#result.id()"
    )
    @PostMapping("/tenants/{tenantId}/subscription")
    public SubscriptionResponse create(
            @PathVariable UUID tenantId,
            @Valid @RequestBody SubscriptionRequest request
    ) {
        return subscriptionService.create(tenantId, request);
    }


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_READ)
    @Operation(summary = "list subscriptions", description = "returns a paginated list of subscriptions.")
    @GetMapping("/subscriptions")
    public PageResponseDto<SubscriptionResponse> findAll(@ModelAttribute PageRequestDto pageRequest) {
        return subscriptionService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_READ)
    @Operation(summary = "get a tenant's subscription", description = "returns the tenant's latest subscription.")
    @GetMapping("/tenants/{tenantId}/subscription")
    public SubscriptionResponse findByTenant(@PathVariable UUID tenantId) {
        return subscriptionService.getByTenant(tenantId);
    }


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_READ)
    @Operation(summary = "get a subscription", description = "returns a single subscription by id.")
    @GetMapping("/subscriptions/{id}")
    public SubscriptionResponse findById(@PathVariable UUID id) {
        return subscriptionService.getById(id);
    }


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_UPDATE)
    @Operation(
            summary = "update subscription status",
            description = "sets the subscription status. Activating a subscription without a "
                    + "billing period starts the first period from now."
    )
    @Audit(
            action = "UPDATE",
            resource = "SUBSCRIPTION",
            description = "Update tenant subscription status",
            entityId = "#id"
    )
    @PutMapping("/subscriptions/{id}/status")
    public SubscriptionResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody SubscriptionStatusRequest request
    ) {
        return subscriptionService.updateStatus(id, request);
    }


    @RequirePermission(PlatformPermissions.SUBSCRIPTION_UPDATE)
    @Operation(
            summary = "cancel a subscription",
            description = "marks the subscription to cancel at period end, or immediately "
                    + "when immediate=true."
    )
    @Audit(
            action = "UPDATE",
            resource = "SUBSCRIPTION",
            description = "Cancel a tenant subscription",
            entityId = "#id"
    )
    @PostMapping("/subscriptions/{id}/cancel")
    public SubscriptionResponse cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) SubscriptionCancelRequest request
    ) {
        return subscriptionService.cancel(id, request);
    }
}
