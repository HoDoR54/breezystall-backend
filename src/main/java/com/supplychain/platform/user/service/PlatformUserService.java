package com.supplychain.platform.user.service;

import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.platform.user.dto.req.CreatePlatformUserRequest;
import com.supplychain.platform.user.entity.PlatformUser;
import com.supplychain.platform.user.repository.PlatformUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformUserService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private final PlatformUserRepository platformUserRepository;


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


    public PlatformUser create(CreatePlatformUserRequest request) {

        PlatformUser user = PlatformUser.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .passwordHash(request.passwordHash())
                .role(request.role())
                .enabled(true)
                .emailVerified(true)
                .build();


        return platformUserRepository.save(user);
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
}