package com.scm.platform.user.service;

import com.scm.common.infrastructure.audit.Audit;
import com.scm.common.shared.exception.DuplicateResourceException;
import com.scm.common.shared.exception.ResourceNotFoundException;
import com.scm.common.shared.util.PageMapper;
import com.scm.common.shared.util.PageableUtils;
import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.auth.service.PlatformRefreshTokenService;
import com.scm.platform.rbac.service.PlatformRoleService;
import com.scm.platform.user.dto.req.CreatePlatformUserRequest;
import com.scm.platform.user.dto.req.UpdatePlatformUserRequest;
import com.scm.platform.user.dto.res.PlatformUserResponse;
import com.scm.platform.user.entity.PlatformUser;
import com.scm.platform.user.mapper.PlatformUserMapper;
import com.scm.platform.user.repository.PlatformUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformUserService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private static final String EMAIL_ALREADY_EXISTS = "PLATFORM_USER_EMAIL_ALREADY_EXISTS";

    private final PlatformUserRepository platformUserRepository;
    private final PlatformUserMapper platformUserMapper;
    private final PlatformRoleService platformRoleService;
    private final PlatformRefreshTokenService platformRefreshTokenService;
    private final PasswordEncoder passwordEncoder;


    public PlatformUser findByEmail(String email) {

        return platformUserRepository.findByEmail(email)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "PlatformUser",
                                email,
                                USER_NOT_FOUND
                        )
                );
    }


    public boolean existsByEmail(String email) {

        return platformUserRepository.existsByEmail(email);
    }


    @Transactional
    @Audit(
            action = "CREATE",
            resource = "PLATFORM_USER",
            description = "Create a platform user",
            entityId = "#result.id"
    )
    public PlatformUserResponse create(CreatePlatformUserRequest request) {

        if (platformUserRepository.existsByEmail(request.getEmail())) {
            throw DuplicateResourceException.of(
                    "user email",
                    request.getEmail(),
                    EMAIL_ALREADY_EXISTS
            );
        }

        PlatformUser user = PlatformUser.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(platformRoleService.findById(request.getRoleId()))
                .enabled(true)
                .emailVerified(true)
                .build();


        return platformUserMapper.toResponse(
                platformUserRepository.save(user)
        );
    }

    public PlatformUser findById(UUID id) {

        return platformUserRepository.findById(id)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "PlatformUser",
                                id,
                                USER_NOT_FOUND
                        )
                );
    }


    @Transactional(readOnly = true)
    public PageResponseDto<PlatformUserResponse> getAll(
            PageRequestDto pageRequest
    ) {

        return PageMapper.from(
                platformUserRepository
                        .findAll(PageableUtils.from(pageRequest))
                        .map(platformUserMapper::toResponse)
        );
    }


    @Transactional(readOnly = true)
    public PlatformUserResponse getByIdResponse(UUID userId) {

        return platformUserMapper.toResponse(
                findById(userId)
        );
    }


    @Transactional
    public PlatformUserResponse update(
            UUID userId,
            UpdatePlatformUserRequest request
    ) {

        PlatformUser user = findById(userId);

        if (!user.getEmail().equalsIgnoreCase(request.getEmail())
                && platformUserRepository.existsByEmail(request.getEmail())) {
            throw DuplicateResourceException.of(
                    "user email",
                    request.getEmail(),
                    EMAIL_ALREADY_EXISTS
            );
        }

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setRole(
                platformRoleService.findById(request.getRoleId())
        );

        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }


        return platformUserMapper.toResponse(
                platformUserRepository.save(user)
        );
    }


    @Transactional
    public void delete(UUID userId) {

        PlatformUser user = findById(userId);

        platformRefreshTokenService.revokeAllByUser(user);

        platformUserRepository.delete(user);
    }


    @Transactional
    public void suspend(UUID userId) {

        PlatformUser user = findById(userId);

        user.setEnabled(false);

        platformUserRepository.save(user);

        // Drop refresh tokens so a suspended user cannot mint new access
        // tokens; the in-flight access token still expires on its own.
        platformRefreshTokenService.revokeAllByUser(user);
    }
}
