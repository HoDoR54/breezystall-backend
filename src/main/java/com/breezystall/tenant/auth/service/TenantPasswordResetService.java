package com.breezystall.tenant.auth.service;

import com.breezystall.common.infrastructure.security.token.TokenHashService;
import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.tenant.auth.entity.TenantPasswordResetToken;
import com.breezystall.tenant.auth.repository.TenantPasswordResetTokenRepository;
import com.breezystall.tenant.user.entity.TenantUser;
import com.breezystall.tenant.user.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Issues and redeems password reset tokens inside a tenant database. Runs
 * against whichever tenant database the current {@code TenantContextHolder}
 * routes to — callers must set the context first (see
 * {@code TenantAuthServiceImpl}).
 */
@Service
@RequiredArgsConstructor
public class TenantPasswordResetService {

    private static final String INVALID_RESET_TOKEN =
            "AUTH_INVALID_RESET_TOKEN";

    private static final Duration TOKEN_TTL = Duration.ofMinutes(30);

    private final TenantPasswordResetTokenRepository resetTokenRepository;
    private final TenantRefreshTokenService refreshTokenService;
    private final TenantUserRepository tenantUserRepository;
    private final TokenHashService hashService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();


    /**
     * Generates a fresh reset token for the user, invalidating any previous
     * unused tokens, and returns the raw token for delivery. The raw value is
     * never stored.
     */
    @Transactional
    public String createForUser(TenantUser user) {

        resetTokenRepository.invalidateAllUnusedForUser(
                user.getId(), Instant.now());

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        resetTokenRepository.save(
                TenantPasswordResetToken.builder()
                        .user(user)
                        .tokenHash(hashService.hash(rawToken))
                        .expiresAt(Instant.now().plus(TOKEN_TTL))
                        .build()
        );

        return rawToken;
    }


    /**
     * Redeems a reset token: sets the user's new password, consumes the token,
     * and revokes every outstanding refresh token — all in one transaction so
     * a failure cannot leave the password changed with live sessions.
     */
    @Transactional
    public void resetPassword(
            String rawToken,
            String newPassword
    ) {

        TenantPasswordResetToken token = resetTokenRepository
                .findByTokenHash(hashService.hash(rawToken))
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid or expired reset token",
                                INVALID_RESET_TOKEN
                        )
                );

        if (!token.isValid()) {
            throw new UnauthorizedException(
                    "Invalid or expired reset token",
                    INVALID_RESET_TOKEN
            );
        }

        TenantUser user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        tenantUserRepository.save(user);

        token.markUsed();
        resetTokenRepository.save(token);

        refreshTokenService.deleteAllForUser(user.getId());
    }


    @Transactional
    public void cleanup() {

        resetTokenRepository.cleanup(Instant.now());
    }
}
