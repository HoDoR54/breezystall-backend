package com.supplychain.common.infrastructure.security.jwt;

import com.supplychain.common.infrastructure.security.authentication.JwtAuthenticationException;
import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.shared.type.UserType;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("unit-test-secret-with-enough-entropy-for-hs256-0123456789");
        properties.setIssuer("supplychain-platform");
        properties.setAccessTokenExpiration(Duration.ofMinutes(15));
        properties.setRefreshTokenExpiration(Duration.ofDays(7));

        jwtService = new JwtService(properties);
        jwtService.init();
    }

    private UserPrincipal principal(UserType type) {
        return UserPrincipal.builder()
                .userId(UUID.randomUUID())
                .roleId(UUID.randomUUID())
                .tenantId(type == UserType.TENANT ? UUID.randomUUID() : null)
                .email("user@example.com")
                .type(type)
                .enabled(true)
                .permissions(Set.of("tenant_user:read"))
                .build();
    }

    @Test
    void accessToken_roundTripsAllClaims() {
        UserPrincipal principal = principal(UserType.TENANT);

        String token = jwtService.generateAccessToken(principal);
        UserPrincipal extracted = jwtService.extractPrincipal(token);

        assertThat(extracted.getUserId()).isEqualTo(principal.getUserId());
        assertThat(extracted.getTenantId()).isEqualTo(principal.getTenantId());
        assertThat(extracted.getRoleId()).isEqualTo(principal.getRoleId());
        assertThat(extracted.getEmail()).isEqualTo(principal.getEmail());
        assertThat(extracted.getType()).isEqualTo(UserType.TENANT);
        assertThat(extracted.isEnabled()).isTrue();
        assertThat(extracted.getPermissions()).containsExactly("tenant_user:read");
    }

    @Test
    void refreshToken_isRejectedAsAccessToken() {
        String refresh = jwtService.generateRefreshToken(principal(UserType.PLATFORM));

        assertThatThrownBy(() -> jwtService.extractPrincipal(refresh))
                .isInstanceOf(JwtAuthenticationException.class)
                .hasMessageContaining("not an access token");
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtService.generateAccessToken(principal(UserType.PLATFORM));
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThatThrownBy(() -> jwtService.extractClaims(tampered))
                .isInstanceOf(JwtAuthenticationException.class);
    }

    @Test
    void blankToken_isRejected() {
        assertThatThrownBy(() -> jwtService.validate(" "))
                .isInstanceOf(JwtAuthenticationException.class)
                .hasMessageContaining("must not be blank");
    }

    @Test
    void claims_carryPurposeAndTenantId() {
        UserPrincipal principal = principal(UserType.TENANT);
        Claims claims = jwtService.extractClaims(jwtService.generateAccessToken(principal));

        assertThat(claims.get("purpose", String.class)).isEqualTo("access");
        assertThat(claims.get("tenantId", String.class))
                .isEqualTo(principal.getTenantId().toString());
    }

    @Test
    void twoFactorToken_roundTripsSubjectAndTenant() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        String token = jwtService.generateTwoFactorToken(userId, tenantId);
        Claims claims = jwtService.extractTwoFactorClaims(token);

        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("purpose", String.class)).isEqualTo("two_factor");
        assertThat(claims.get("tenantId", String.class))
                .isEqualTo(tenantId.toString());
        // No permissions or role claims leak into the pending token.
        assertThat(claims.get("permissions")).isNull();
    }

    @Test
    void twoFactorToken_isRejectedAsAccessToken() {
        String token = jwtService.generateTwoFactorToken(
                UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> jwtService.extractPrincipal(token))
                .isInstanceOf(JwtAuthenticationException.class);
    }

    @Test
    void accessToken_isRejectedAsTwoFactorToken() {
        String token = jwtService.generateAccessToken(principal(UserType.TENANT));

        assertThatThrownBy(() -> jwtService.extractTwoFactorClaims(token))
                .isInstanceOf(JwtAuthenticationException.class)
                .hasMessageContaining("two-factor");
    }
}
