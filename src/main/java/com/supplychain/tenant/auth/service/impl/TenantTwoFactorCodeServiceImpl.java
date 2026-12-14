package com.supplychain.tenant.auth.service.impl;

import com.supplychain.common.infrastructure.security.token.TokenHashService;
import com.supplychain.common.shared.exception.UnauthorizedException;
import com.supplychain.tenant.auth.entity.TenantTwoFactorCode;
import com.supplychain.tenant.auth.repository.TenantTwoFactorCodeRepository;
import com.supplychain.tenant.auth.service.TenantTwoFactorCodeService;
import com.supplychain.tenant.user.entity.TenantUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TenantTwoFactorCodeServiceImpl implements TenantTwoFactorCodeService {

    private static final String INVALID_TWO_FACTOR_CODE = "AUTH_INVALID_TWO_FACTOR_CODE";

    private static final Duration CODE_TTL = Duration.ofMinutes(10);

    private final TenantTwoFactorCodeRepository repository;
    private final TokenHashService hashService;
    private final SecureRandom secureRandom = new SecureRandom();


    @Override
    @Transactional
    public String createForUser(TenantUser user) {

        // One live code per user — expire the previous ones so an old email
        // cannot be replayed after a re-request.
        repository.expireAllUnusedForUser(user.getId(), Instant.now());

        String rawCode = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        repository.save(
                TenantTwoFactorCode.builder()
                        .user(user)
                        .codeHash(hashService.hash(rawCode))
                        .expiresAt(Instant.now().plus(CODE_TTL))
                        .build()
        );

        return rawCode;
    }


    @Override
    @Transactional
    public void verify(TenantUser user, String rawCode) {

        TenantTwoFactorCode code = repository
                .findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "No pending verification code — request a new one",
                                INVALID_TWO_FACTOR_CODE
                        )
                );

        if (!code.isValid()) {
            throw new UnauthorizedException(
                    "Verification code expired — request a new one",
                    INVALID_TWO_FACTOR_CODE
            );
        }

        code.recordAttempt();

        if (!hashService.hash(rawCode).equals(code.getCodeHash())) {
            repository.save(code);
            throw new UnauthorizedException(
                    "Invalid verification code",
                    INVALID_TWO_FACTOR_CODE
            );
        }

        code.markUsed();
        repository.save(code);
    }


    @Override
    @Transactional
    public void cleanup() {

        repository.cleanup(Instant.now());
    }
}
