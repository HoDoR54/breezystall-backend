package com.supplychain.common.infrastructure.security.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;


@Component
@Getter
@Setter
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    private String secret;

    private String issuer = "supplychain-platform";

    private Duration accessTokenExpiration = Duration.ofMinutes(15);

    private Duration refreshTokenExpiration = Duration.ofDays(7);

    /**
     * Lifetime of the short-lived token handed out after a correct password
     * when the account has two-factor enabled. It only authorizes the
     * {@code /two-factor/request|verify} exchange, never a normal endpoint.
     */
    private Duration twoFactorTokenExpiration = Duration.ofMinutes(5);
}