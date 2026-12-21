package com.breezystall.tenant.auth.service.impl;

import com.breezystall.common.infrastructure.security.token.TokenHashService;
import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.tenant.auth.entity.TenantTwoFactorCode;
import com.breezystall.tenant.auth.repository.TenantTwoFactorCodeRepository;
import com.breezystall.tenant.user.entity.TenantUser;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantTwoFactorCodeServiceImplTest {

    @Mock
    private TenantTwoFactorCodeRepository repository;

    @InjectMocks
    private TenantTwoFactorCodeServiceImpl service;

    private TenantUser user;
    private TokenHashService hashService;


    @BeforeEach
    void setUp() {
        // Real hasher — the code↔hash contract is what matters here.
        hashService = new TokenHashService();
        service = new TenantTwoFactorCodeServiceImpl(repository, hashService);

        user = new TenantUser();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
    }


    @Test
    void createForUser_returnsSixDigitCodeAndExpiresPrevious() {
        String code = service.createForUser(user);

        assertThat(code).matches("\\d{6}");
        verify(repository).expireAllUnusedForUser(any(), any(Instant.class));

        ArgumentCaptor<TenantTwoFactorCode> captor =
                ArgumentCaptor.forClass(TenantTwoFactorCode.class);
        verify(repository).save(captor.capture());

        TenantTwoFactorCode saved = captor.getValue();
        assertThat(saved.getCodeHash()).isEqualTo(hashService.hash(code));
        assertThat(saved.getCodeHash()).isNotEqualTo(code);
        assertThat(saved.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void verify_acceptsMatchingCodeAndMarksUsed() {
        TenantTwoFactorCode code = pendingCode("123456");
        when(repository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(code));

        service.verify(user, "123456");

        assertThat(code.getUsedAt()).isNotNull();
        assertThat(code.getAttemptCount()).isEqualTo(1);
        verify(repository).save(code);
    }

    @Test
    void verify_wrongCode_recordsAttemptAndThrows() {
        TenantTwoFactorCode code = pendingCode("123456");
        when(repository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(code));

        assertThatThrownBy(() -> service.verify(user, "999999"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid verification code");

        assertThat(code.getAttemptCount()).isEqualTo(1);
        assertThat(code.getUsedAt()).isNull();
    }

    @Test
    void verify_noPendingCode_throws() {
        when(repository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(user, "123456"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("request a new one");
    }

    @Test
    void verify_expiredCode_throwsWithoutRecordingAttempt() {
        TenantTwoFactorCode code = TenantTwoFactorCode.builder()
                .user(user)
                .codeHash(hashService.hash("123456"))
                .expiresAt(Instant.now().minusSeconds(60))
                .build();
        when(repository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(code));

        assertThatThrownBy(() -> service.verify(user, "123456"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("expired");

        assertThat(code.getAttemptCount()).isZero();
        verify(repository, never()).save(any());
    }

    @Test
    void verify_exhaustedAttempts_throws() {
        TenantTwoFactorCode code = TenantTwoFactorCode.builder()
                .user(user)
                .codeHash(hashService.hash("123456"))
                .expiresAt(Instant.now().plusSeconds(600))
                .attemptCount(TenantTwoFactorCode.MAX_ATTEMPTS)
                .build();
        when(repository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(code));

        assertThatThrownBy(() -> service.verify(user, "123456"))
                .isInstanceOf(UnauthorizedException.class);
    }


    private TenantTwoFactorCode pendingCode(String rawCode) {
        return TenantTwoFactorCode.builder()
                .user(user)
                .codeHash(hashService.hash(rawCode))
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
    }
}
