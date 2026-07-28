package com.supplychain.platform.auth.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/auth")
@Tag(name = "Admin Auth", description = "Authentication Endpoints for SaaS Admins")
public class PlatformAuthController {
}
