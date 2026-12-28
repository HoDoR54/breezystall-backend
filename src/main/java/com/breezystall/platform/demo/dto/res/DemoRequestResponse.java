package com.breezystall.platform.demo.dto.res;

import com.breezystall.platform.demo.enums.DemoRequestStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class DemoRequestResponse {

    private UUID id;

    private String name;

    private String shopName;

    private String phone;

    private String email;

    private String message;

    private DemoRequestStatus status;

    private String tenantSlug;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
