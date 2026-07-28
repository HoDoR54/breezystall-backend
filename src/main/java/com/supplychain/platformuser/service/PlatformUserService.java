package com.supplychain.platformuser.service;

import com.supplychain.common.exception.ResourceNotFoundException;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformuser.dto.req.CreatePlatformUserRequest;
import com.supplychain.platformuser.entity.PlatformUser;
import com.supplychain.platformuser.repository.PlatformUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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
}