package com.breezystall.tenant.auth.service;

import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.common.infrastructure.security.token.TokenHashService;
import com.breezystall.tenant.auth.entity.TenantRefreshToken;
import com.breezystall.tenant.auth.repository.TenantRefreshTokenRepository;
import com.breezystall.tenant.user.entity.TenantUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantRefreshTokenServiceTest {

    @Mock
    private TenantRefreshTokenRepository repository;

    @Mock
    private TokenHashService hashService;

    @InjectMocks
    private TenantRefreshTokenService service;

    private TenantUser user() {
        TenantUser user = new TenantUser();
        user.setId(UUID.randomUUID());
        return user;
    }

    @Test
    void save_storesHashedTokenWithExpiry() {
        TenantUser user = user();
        when(hashService.hash("raw-token")).thenReturn("hashed");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.save(user, "raw-token", 3600);

        ArgumentCaptor<TenantRefreshToken> captor =
                ArgumentCaptor.forClass(TenantRefreshToken.class);
        verify(repository).save(captor.capture());

        TenantRefreshToken saved = captor.getValue();
        assertThat(saved.getTokenHash()).isEqualTo("hashed");
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getExpiresAt())
                .isAfter(Instant.now().plusSeconds(3500));
        assertThat(saved.isRevoked()).isFalse();
    }

    @Test
    void verify_unknownToken_throwsUnauthorized() {
        when(hashService.hash("bad")).thenReturn("h");
        when(repository.findByTokenHash("h")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify("bad"))
                .isInstanceOf(UnauthorizedException.class)
                .extracting("errorCode")
                .isEqualTo("AUTH_INVALID_REFRESH_TOKEN");
    }

    @Test
    void verify_revokedToken_throwsUnauthorized() {
        TenantRefreshToken token = TenantRefreshToken.builder()
                .tokenHash("h")
                .expiresAt(Instant.now().plusSeconds(60))
                .revoked(true)
                .build();
        token.revoke();

        when(hashService.hash("raw")).thenReturn("h");
        when(repository.findByTokenHash("h")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.verify("raw"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void verify_expiredToken_throwsUnauthorized() {
        TenantRefreshToken token = TenantRefreshToken.builder()
                .tokenHash("h")
                .expiresAt(Instant.now().minusSeconds(60))
                .build();

        when(hashService.hash("raw")).thenReturn("h");
        when(repository.findByTokenHash("h")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.verify("raw"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void verify_validToken_returnsIt() {
        TenantRefreshToken token = TenantRefreshToken.builder()
                .tokenHash("h")
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        when(hashService.hash("raw")).thenReturn("h");
        when(repository.findByTokenHash("h")).thenReturn(Optional.of(token));

        assertThat(service.verify("raw")).isSameAs(token);
    }

    @Test
    void revoke_marksTokenRevoked() {
        TenantRefreshToken token = TenantRefreshToken.builder()
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.revoke(token);

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.getRevokedAt()).isNotNull();
        verify(repository).save(token);
    }
}
