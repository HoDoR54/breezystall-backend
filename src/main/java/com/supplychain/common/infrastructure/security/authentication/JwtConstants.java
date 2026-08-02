package com.supplychain.common.infrastructure.security.authentication;

import org.springframework.stereotype.Component;

@Component
public class JwtConstants {
    public final String AUTHORIZATION_HEADER = "Authorization";
    public final String BEARER_PREFIX = "Bearer ";
    public final String JWT_EXCEPTION_ATTRIBUTE = "jwt_exception";
}
