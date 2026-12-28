package com.breezystall.platform.demo.dto.res;

/**
 * Result of approving a demo request: the updated request plus the sign-in
 * credentials of the provisioned workspace's root user. The temporary
 * password is never persisted — this response (and the credentials email)
 * is the only place it appears.
 */
public record DemoRequestApprovalResponse(

        DemoRequestResponse request,

        String tenantSlug,

        String temporaryPassword

) {}
