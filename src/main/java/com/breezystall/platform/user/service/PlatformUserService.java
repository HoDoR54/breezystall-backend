package com.breezystall.platform.user.service;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.mail.EmailTemplateRenderer;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.util.PageableUtils;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.auth.service.PlatformRefreshTokenService;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.service.PlatformRoleService;
import com.breezystall.platform.user.dto.req.CreatePlatformUserRequest;
import com.breezystall.platform.user.dto.req.UpdatePlatformUserRequest;
import com.breezystall.platform.user.dto.res.PlatformUserResponse;
import com.breezystall.platform.user.entity.PlatformUser;
import com.breezystall.platform.user.mapper.PlatformUserMapper;
import com.breezystall.platform.user.repository.PlatformUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformUserService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private static final String EMAIL_ALREADY_EXISTS = "PLATFORM_USER_EMAIL_ALREADY_EXISTS";

    private static final String SYSTEM_ROLE_NOT_ASSIGNABLE = "SYSTEM_ROLE_NOT_ASSIGNABLE";

    private final PlatformUserRepository platformUserRepository;
    private final PlatformUserMapper platformUserMapper;
    private final PlatformRoleService platformRoleService;
    private final PlatformRefreshTokenService platformRefreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final EmailTemplateRenderer emailTemplateRenderer;

    @Value("${APP_FRONTEND_URL:}")
    private String frontendUrl;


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

        return create(request, true, false, true);
    }


    /**
     * Bootstrap-only path: system roles (e.g. SUPER_ADMIN) are assignable here
     * because this is the grant flow {@link #requireAssignableRole} defers to.
     * Never exposed on a controller.
     */
    @Audit(
            action = "CREATE",
            resource = "PLATFORM_USER",
            description = "Create a platform user",
            entityId = "#result.id"
    )
    public PlatformUserResponse createSystemUser(CreatePlatformUserRequest request) {

        return create(request, false, true, false);
    }


    private PlatformUserResponse create(
            CreatePlatformUserRequest request,
            boolean sendCredentialsEmail,
            boolean allowSystemRole,
            boolean mustChangePassword
    ) {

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
                .role(allowSystemRole
                        ? platformRoleService.findById(request.getRoleId())
                        : requireAssignableRole(request.getRoleId(), null))
                .enabled(true)
                .emailVerified(true)
                .mustChangePassword(mustChangePassword)
                .build();


        PlatformUserResponse response = platformUserMapper.toResponse(
                platformUserRepository.save(user)
        );

        if (sendCredentialsEmail) {
            sendCredentialsEmail(request);
        }

        return response;
    }


    /**
     * Emails the new user their sign-in credentials. Mail failure must not
     * fail user creation — the account already exists and the admin can
     * share credentials manually — so every error is logged and swallowed.
     */
    private void sendCredentialsEmail(CreatePlatformUserRequest request) {

        try {
            String loginUrl = frontendUrl == null || frontendUrl.isBlank()
                    ? ""
                    : frontendUrl + "/login";
            String signInCta = loginUrl.isBlank()
                    ? "the BreezyStall platform sign-in page"
                    : "<a href=\"" + loginUrl + "\" style=\"display:block;"
                            + "background-color:#7e4d3a;color:#ffffff;"
                            + "font-size:14px;font-weight:500;line-height:20px;"
                            + "padding:10px 16px;border-radius:8px;"
                            + "text-align:center;text-decoration:none;"
                            + "font-family:Arial,Helvetica,sans-serif;\">"
                            + "Sign in to BreezyStall</a>";

            Map<String, String> variables = Map.of(
                    "firstName", request.getFirstName(),
                    "email", request.getEmail(),
                    "password", request.getPassword(),
                    "signInCta", signInCta
            );

            String htmlBody = emailTemplateRenderer.render(
                    "platform-user-credentials",
                    variables
            );
            String textBody = "Hi " + request.getFirstName() + ",\n\n"
                    + "An account has been created for you on the BreezyStall platform.\n"
                    + "You can sign in at "
                    + (loginUrl.isBlank() ? "the BreezyStall platform sign-in page" : loginUrl)
                    + " using the credentials below.\n\n"
                    + "Email: " + request.getEmail() + "\n"
                    + "Password: " + request.getPassword() + "\n\n"
                    + "Keep this email safe — it contains your sign-in password.\n"
                    + "If you did not expect this message, please contact your administrator.\n";

            emailService.sendHtmlEmail(
                    request.getEmail(),
                    "Your BreezyStall platform account",
                    htmlBody,
                    textBody,
                    Map.of(
                            "logo",
                            new ClassPathResource("mail/images/logo-dark.png")
                    )
            );
        } catch (Exception e) {
            log.warn(
                    "Failed to send platform user credentials email to={}",
                    request.getEmail(),
                    e
            );
        }
    }

    /**
     * System roles (e.g. SUPER_ADMIN) are managed by bootstrap/grant flows,
     * never by user create/update — there can be only one super admin.
     */
    private PlatformRole requireAssignableRole(UUID roleId, PlatformRole currentRole) {

        PlatformRole role = platformRoleService.findById(roleId);

        // Keeping the same system role (e.g. editing the super admin's
        // profile) is fine; assigning one to another user is not.
        boolean unchanged = currentRole != null
                && currentRole.getId().equals(role.getId());

        if (role.isSystem() && !unchanged) {
            throw new BusinessException(
                    "The " + role.getName()
                            + " role cannot be assigned to platform users",
                    SYSTEM_ROLE_NOT_ASSIGNABLE
            );
        }

        return role;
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
    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_USER",
            description = "Update a platform user",
            entityId = "#userId"
    )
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
        user.setRole(requireAssignableRole(request.getRoleId(), user.getRole()));

        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }


        return platformUserMapper.toResponse(
                platformUserRepository.save(user)
        );
    }


    /**
     * Self-service password update. Any successful change also clears the
     * first-login flag — the account now holds a user-chosen credential.
     */
    @Transactional
    public void updatePassword(UUID userId, String newPassword) {

        PlatformUser user = findById(userId);

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);

        platformUserRepository.save(user);
    }


    @Transactional
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_USER",
            description = "Delete a platform user",
            entityId = "#userId"
    )
    public void delete(UUID userId) {

        PlatformUser user = findById(userId);

        platformRefreshTokenService.revokeAllByUser(user);

        platformUserRepository.delete(user);
    }


    @Transactional
    @Audit(
            action = "SUSPEND",
            resource = "PLATFORM_USER",
            description = "Suspend a platform user",
            entityId = "#userId"
    )
    public void suspend(UUID userId) {

        PlatformUser user = findById(userId);

        user.setEnabled(false);

        platformUserRepository.save(user);

        // Drop refresh tokens so a suspended user cannot mint new access
        // tokens; the in-flight access token still expires on its own.
        platformRefreshTokenService.revokeAllByUser(user);
    }
}
