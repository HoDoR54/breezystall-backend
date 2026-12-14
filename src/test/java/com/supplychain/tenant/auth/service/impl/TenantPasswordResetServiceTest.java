package com.supplychain.tenant.auth.service.impl;

import com.supplychain.common.infrastructure.security.token.TokenHashService;
import com.supplychain.common.shared.exception.UnauthorizedException;
import com.supplychain.tenant.auth.entity.TenantPasswordResetToken;
import com.supplychain.tenant.auth.repository.TenantPasswordResetTokenRepository;
import com.supplychain.tenant.auth.service.TenantPasswordResetService;
import com.supplychain.tenant.auth.service.TenantRefreshTokenService;
import com.supplychain.tenant.user.entity.TenantUser;
import com.supplychain.tenant.user.repository.TenantUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantPasswordResetServiceTest {

    @Mock
    private TenantPasswordResetTokenRepository resetTokenRepository;

    @Mock
    private TenantRefreshTokenService refreshTokenService;

    @Mock
    private TenantUserRepository tenantUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private TenantPasswordResetService service;

    private TokenHashService hashService;
    private TenantUser user;


    @BeforeEach
    void setUp() {
        hashService = new TokenHashService();
        service = new TenantPasswordResetService(
                resetTokenRepository,
                refreshTokenService,
                tenantUserRepository,
                hashService,
                passwordEncoder
        );

        user = new TenantUser();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setPasswordHash("old-hash");
    }


    @Test
    void createForUser_invalidatesPreviousAndStoresHash() {
        String rawToken = service.createForUser(user);

        assertThat(rawToken).isNotBlank();
        verify(resetTokenRepository).invalidateAllUnusedForUser(
                any(), any(Instant.class));

        ArgumentCaptor<TenantPasswordResetToken> captor =
                ArgumentCaptor.forClass(TenantPasswordResetToken.class);
        verify(resetTokenRepository).save(captor.capture());

        TenantPasswordResetToken saved = captor.getValue();
        assertThat(saved.getTokenHash()).isEqualTo(hashService.hash(rawToken));
        assertThat(saved.getTokenHash()).isNotEqualTo(rawToken);
        assertThat(saved.getExpiresAt()).isAfter(Instant.now());
    }


    @Test
    void resetPassword_updatesPasswordConsumesTokenAndRevokesRefresh() {
        TenantPasswordResetToken token = validToken("raw-token");
        when(resetTokenRepository.findByTokenHash(hashService.hash("raw-token")))
                .thenReturn(Optional.of(token));
        when(passwordEncoder.encode("new-password-123")).thenReturn("new-hash");

        service.resetPassword("raw-token", "new-password-123");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(token.getUsedAt()).isNotNull();
        verify(tenantUserRepository).save(user);
        verify(resetTokenRepository).save(token);
        verify(refreshTokenService).deleteAllForUser(user.getId());
    }


    @Test
    void resetPassword_unknownToken_throws() {
        when(resetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("nope", "new-password-123"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("reset token");

        verify(refreshTokenService, never()).deleteAllForUser(any());
    }


    @Test
    void resetPassword_usedToken_throws() {
        TenantPasswordResetToken token = validToken("raw-token");
        token.markUsed();
        when(resetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.resetPassword("raw-token", "new-password-123"))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(refreshTokenService, never()).deleteAllForUser(any());
    }


    @Test
    void resetPassword_expiredToken_throws() {
        TenantPasswordResetToken token = TenantPasswordResetToken.builder()
                .user(user)
                .tokenHash(hashService.hash("raw-token"))
                .expiresAt(Instant.now().minusSeconds(60))
                .build();
        when(resetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.resetPassword("raw-token", "new-password-123"))
                .isInstanceOf(UnauthorizedException.class);
    }


    private TenantPasswordResetToken validToken(String rawToken) {
        return TenantPasswordResetToken.builder()
                .user(user)
                .tokenHash(hashService.hash(rawToken))
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
    }
}
