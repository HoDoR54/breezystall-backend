package com.supplychain.tenant.auth.service.impl;

import com.supplychain.common.infrastructure.mail.EmailService;
import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.infrastructure.security.jwt.JwtProperties;
import com.supplychain.common.infrastructure.security.totp.TotpService;
import com.supplychain.common.shared.exception.BusinessException;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.common.shared.exception.UnauthorizedException;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorDisableRequest;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorSetupRequest;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.supplychain.tenant.auth.dto.res.TenantTwoFactorSetupResponse;
import com.supplychain.tenant.auth.service.TenantTwoFactorCodeService;
import com.supplychain.tenant.auth.service.TenantTwoFactorService;
import com.supplychain.tenant.user.entity.TenantUser;
import com.supplychain.tenant.user.enums.TwoFactorMethod;
import com.supplychain.tenant.user.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Enrollment and management of opt-in two-factor authentication. These
 * methods run inside the authenticated request's transaction, so the tenant
 * context is already set by the filter and repositories resolve to the
 * tenant pool.
 */
@Service
@RequiredArgsConstructor
public class TenantTwoFactorServiceImpl implements TenantTwoFactorService {

    private static final String USER_NOT_FOUND = "TENANT_USER_NOT_FOUND";
    private static final String TWO_FACTOR_ALREADY_ENABLED = "AUTH_TWO_FACTOR_ALREADY_ENABLED";
    private static final String TWO_FACTOR_NOT_ENROLLED = "AUTH_TWO_FACTOR_NOT_ENROLLED";
    private static final String TWO_FACTOR_PENDING = "AUTH_TWO_FACTOR_NOT_PENDING";
    private static final String TWO_FACTOR_EMAIL_ONLY = "AUTH_TWO_FACTOR_EMAIL_ONLY";
    private static final String INVALID_TWO_FACTOR_CODE = "AUTH_INVALID_TWO_FACTOR_CODE";
    private static final String INVALID_PASSWORD = "AUTH_INVALID_CREDENTIALS";

    private final TenantUserRepository tenantUserRepository;
    private final TenantTwoFactorCodeService twoFactorCodeService;
    private final TotpService totpService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final JwtProperties jwtProperties;


    @Override
    @Transactional
    public TenantTwoFactorSetupResponse setup(
            UserPrincipal principal,
            TenantTwoFactorSetupRequest request
    ) {

        TenantUser user = findUser(principal.getUserId());

        if (user.isTwoFactorEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is already enabled — disable it first to switch methods",
                    TWO_FACTOR_ALREADY_ENABLED
            );
        }

        // Pending state only — twoFactorEnabled flips on successful verify.
        user.setTwoFactorMethod(request.getType());

        if (request.getType() == TwoFactorMethod.GOOGLE_AUTHENTICATOR) {

            String secret = totpService.generateSecret();
            user.setTotpSecret(secret);

            tenantUserRepository.save(user);

            return new TenantTwoFactorSetupResponse(
                    secret,
                    totpService.generateOtpAuthUri(
                            secret,
                            user.getEmail(),
                            jwtProperties.getIssuer()
                    )
            );
        }

        // EMAIL needs no client-side material; a stale TOTP secret from an
        // abandoned GA enrollment is dropped.
        user.setTotpSecret(null);
        tenantUserRepository.save(user);

        return null;
    }


    @Override
    @Transactional
    public void requestCode(UserPrincipal principal) {

        TenantUser user = findUser(principal.getUserId());

        if (user.getTwoFactorMethod() != TwoFactorMethod.EMAIL) {
            throw new BusinessException(
                    "Verification codes are only sent for the EMAIL channel",
                    TWO_FACTOR_EMAIL_ONLY
            );
        }

        String code = twoFactorCodeService.createForUser(user);

        emailService.sendEmail(
                user.getEmail(),
                "Your verification code",
                "Your two-factor verification code is: " + code
                        + "\n\nIt expires in 10 minutes. If you did not request it, ignore this email."
        );
    }


    @Override
    @Transactional
    public void verify(
            UserPrincipal principal,
            TenantTwoFactorVerifyRequest request
    ) {

        TenantUser user = findUser(principal.getUserId());

        if (user.isTwoFactorEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is already enabled",
                    TWO_FACTOR_ALREADY_ENABLED
            );
        }

        if (user.getTwoFactorMethod() == null) {
            throw new BusinessException(
                    "No two-factor enrollment in progress — call /two-factor/setup first",
                    TWO_FACTOR_PENDING
            );
        }

        boolean valid = switch (user.getTwoFactorMethod()) {
            case EMAIL -> {
                twoFactorCodeService.verify(user, request.getCode());
                yield true;
            }
            case GOOGLE_AUTHENTICATOR ->
                    totpService.verify(user.getTotpSecret(), request.getCode());
        };

        if (!valid) {
            throw new UnauthorizedException(
                    "Invalid verification code",
                    INVALID_TWO_FACTOR_CODE
            );
        }

        user.setTwoFactorEnabled(true);
        tenantUserRepository.save(user);
    }


    @Override
    @Transactional
    public void disable(
            UserPrincipal principal,
            TenantTwoFactorDisableRequest request
    ) {

        TenantUser user = findUser(principal.getUserId());

        if (!user.isTwoFactorEnabled()) {
            throw new BusinessException(
                    "Two-factor authentication is not enabled",
                    TWO_FACTOR_NOT_ENROLLED
            );
        }

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        )) {
            throw new UnauthorizedException(
                    "Invalid password",
                    INVALID_PASSWORD
            );
        }

        user.setTwoFactorEnabled(false);
        user.setTwoFactorMethod(null);
        user.setTotpSecret(null);

        tenantUserRepository.save(user);
    }


    private TenantUser findUser(UUID userId) {

        return tenantUserRepository.findById(userId)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantUser",
                                userId,
                                USER_NOT_FOUND
                        )
                );
    }
}
