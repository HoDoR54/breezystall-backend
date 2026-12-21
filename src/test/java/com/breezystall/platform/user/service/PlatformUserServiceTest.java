package com.breezystall.platform.user.service;

import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.auth.service.PlatformRefreshTokenService;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.service.PlatformRoleService;
import com.breezystall.platform.user.dto.req.CreatePlatformUserRequest;
import com.breezystall.platform.user.dto.req.UpdatePlatformUserRequest;
import com.breezystall.platform.user.dto.res.PlatformUserResponse;
import com.breezystall.platform.user.entity.PlatformUser;
import com.breezystall.platform.user.mapper.PlatformUserMapper;
import com.breezystall.platform.user.repository.PlatformUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformUserServiceTest {

    @Mock
    private PlatformUserRepository platformUserRepository;

    @Mock
    private PlatformUserMapper platformUserMapper;

    @Mock
    private PlatformRoleService platformRoleService;

    @Mock
    private PlatformRefreshTokenService platformRefreshTokenService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PlatformUserService platformUserService;

    private UUID userId;
    private PlatformUser user;
    private PlatformRole role;
    private UpdatePlatformUserRequest updateRequest;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();

        role = PlatformRole.builder()
                .name("ADMIN")
                .build();
        role.setId(UUID.randomUUID());

        user = PlatformUser.builder()
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .role(role)
                .enabled(true)
                .build();
        user.setId(userId);

        updateRequest = new UpdatePlatformUserRequest();
        updateRequest.setFirstName("Janet");
        updateRequest.setLastName("Doe");
        updateRequest.setEmail("janet@example.com");
        updateRequest.setRoleId(role.getId());
        updateRequest.setEnabled(true);
    }

    @Test
    void create_shouldCreateUserWithEncodedPassword() {

        CreatePlatformUserRequest request = new CreatePlatformUserRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john@example.com");
        request.setPassword("secret123");
        request.setRoleId(role.getId());

        when(platformUserRepository.existsByEmail("john@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(role.getId()))
                .thenReturn(role);
        when(passwordEncoder.encode("secret123"))
                .thenReturn("encoded-hash");
        when(platformUserRepository.save(any(PlatformUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PlatformUserResponse response = PlatformUserResponse.builder()
                .id(UUID.randomUUID())
                .email("john@example.com")
                .build();
        when(platformUserMapper.toResponse(any(PlatformUser.class)))
                .thenReturn(response);

        PlatformUserResponse result = platformUserService.create(request);

        assertThat(result.getEmail()).isEqualTo("john@example.com");

        var captor = org.mockito.ArgumentCaptor.forClass(PlatformUser.class);
        verify(platformUserRepository).save(captor.capture());
        PlatformUser saved = captor.getValue();
        assertThat(saved.getFirstName()).isEqualTo("John");
        assertThat(saved.getLastName()).isEqualTo("Smith");
        assertThat(saved.getEmail()).isEqualTo("john@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("encoded-hash");
        assertThat(saved.getRole()).isEqualTo(role);
        assertThat(saved.isEnabled()).isTrue();
        assertThat(saved.isEmailVerified()).isTrue();
    }

    @Test
    void create_shouldThrowWhenEmailTaken() {

        CreatePlatformUserRequest request = new CreatePlatformUserRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("jane@example.com");
        request.setPassword("secret123");
        request.setRoleId(role.getId());

        when(platformUserRepository.existsByEmail("jane@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> platformUserService.create(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(platformUserRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void create_shouldThrowWhenRoleNotFound() {

        CreatePlatformUserRequest request = new CreatePlatformUserRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john@example.com");
        request.setPassword("secret123");
        request.setRoleId(role.getId());

        when(platformUserRepository.existsByEmail("john@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(role.getId()))
                .thenThrow(ResourceNotFoundException.of(
                        "PlatformRole", role.getId(), "ROLE_NOT_FOUND"));

        assertThatThrownBy(() -> platformUserService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(platformUserRepository, never()).save(any());
    }

    @Test
    void update_shouldUpdateUserIncludingRole() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformUserRepository.existsByEmail("janet@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(role.getId()))
                .thenReturn(role);
        when(platformUserRepository.save(any(PlatformUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PlatformUserResponse response = PlatformUserResponse.builder()
                .id(userId)
                .email("janet@example.com")
                .build();
        when(platformUserMapper.toResponse(any(PlatformUser.class)))
                .thenReturn(response);

        PlatformUserResponse result =
                platformUserService.update(userId, updateRequest);

        assertThat(result.getEmail()).isEqualTo("janet@example.com");
        assertThat(user.getFirstName()).isEqualTo("Janet");
        assertThat(user.getEmail()).isEqualTo("janet@example.com");
        assertThat(user.getRole()).isEqualTo(role);
        verify(platformRefreshTokenService, never()).revokeAllByUser(any());
    }

    @Test
    void create_shouldThrowWhenRoleIsSystem() {

        PlatformRole systemRole = PlatformRole.builder()
                .name("SUPER_ADMIN")
                .system(true)
                .build();
        systemRole.setId(UUID.randomUUID());

        CreatePlatformUserRequest request = new CreatePlatformUserRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john@example.com");
        request.setPassword("secret123");
        request.setRoleId(systemRole.getId());

        when(platformUserRepository.existsByEmail("john@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(systemRole.getId()))
                .thenReturn(systemRole);

        assertThatThrownBy(() -> platformUserService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot be assigned");

        verify(platformUserRepository, never()).save(any());
    }

    @Test
    void update_shouldThrowWhenAssigningSystemRole() {

        PlatformRole systemRole = PlatformRole.builder()
                .name("SUPER_ADMIN")
                .system(true)
                .build();
        systemRole.setId(UUID.randomUUID());

        updateRequest.setRoleId(systemRole.getId());

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformUserRepository.existsByEmail("janet@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(systemRole.getId()))
                .thenReturn(systemRole);

        assertThatThrownBy(() ->
                platformUserService.update(userId, updateRequest)
        ).isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot be assigned");

        verify(platformUserRepository, never()).save(any());
    }

    @Test
    void update_shouldAllowKeepingSameSystemRole() {

        PlatformRole systemRole = PlatformRole.builder()
                .name("SUPER_ADMIN")
                .system(true)
                .build();
        systemRole.setId(UUID.randomUUID());
        user.setRole(systemRole);

        updateRequest.setRoleId(systemRole.getId());

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformUserRepository.existsByEmail("janet@example.com"))
                .thenReturn(false);
        when(platformRoleService.findById(systemRole.getId()))
                .thenReturn(systemRole);
        when(platformUserRepository.save(any(PlatformUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platformUserMapper.toResponse(any(PlatformUser.class)))
                .thenReturn(PlatformUserResponse.builder().build());

        platformUserService.update(userId, updateRequest);

        verify(platformUserRepository).save(user);
    }

    @Test
    void update_shouldThrowWhenEmailTaken() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformUserRepository.existsByEmail("janet@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                platformUserService.update(userId, updateRequest)
        ).isInstanceOf(DuplicateResourceException.class);

        verify(platformUserRepository, never()).save(any());
    }

    @Test
    void update_shouldNotCheckDuplicateWhenEmailUnchanged() {

        updateRequest.setEmail("JANE@example.com");

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformRoleService.findById(role.getId()))
                .thenReturn(role);
        when(platformUserRepository.save(any(PlatformUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platformUserMapper.toResponse(any(PlatformUser.class)))
                .thenReturn(PlatformUserResponse.builder().build());

        platformUserService.update(userId, updateRequest);

        verify(platformUserRepository, never()).existsByEmail(any());
    }

    @Test
    void update_shouldThrowWhenUserNotFound() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                platformUserService.update(userId, updateRequest)
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void suspend_shouldDisableUserAndRevokeRefreshTokens() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(platformUserRepository.save(any(PlatformUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        platformUserService.suspend(userId);

        assertThat(user.isEnabled()).isFalse();
        verify(platformUserRepository).save(user);
        verify(platformRefreshTokenService).revokeAllByUser(user);
    }

    @Test
    void delete_shouldRevokeRefreshTokensAndDeleteUser() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.of(user));

        platformUserService.delete(userId);

        verify(platformRefreshTokenService).revokeAllByUser(user);
        verify(platformUserRepository).delete(user);
    }

    @Test
    void delete_shouldThrowWhenUserNotFound() {

        when(platformUserRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                platformUserService.delete(userId)
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(platformRefreshTokenService, never()).revokeAllByUser(any());
        verify(platformUserRepository, never()).delete(any());
    }
}
