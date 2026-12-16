package com.scm.platform.user.service;

import com.scm.common.shared.exception.DuplicateResourceException;
import com.scm.common.shared.exception.ResourceNotFoundException;
import com.scm.platform.auth.service.PlatformRefreshTokenService;
import com.scm.platform.rbac.entity.PlatformRole;
import com.scm.platform.rbac.service.PlatformRoleService;
import com.scm.platform.user.dto.req.UpdatePlatformUserRequest;
import com.scm.platform.user.dto.res.PlatformUserResponse;
import com.scm.platform.user.entity.PlatformUser;
import com.scm.platform.user.mapper.PlatformUserMapper;
import com.scm.platform.user.repository.PlatformUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
