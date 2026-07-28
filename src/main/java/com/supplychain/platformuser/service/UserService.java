package com.supplychain.platformuser.service;

import com.supplychain.common.exception.ResourceNotFoundException;
import com.supplychain.platformuser.entity.PlatformUser;
import com.supplychain.platformuser.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private final UserRepository userRepository;

    public PlatformUser findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "User",
                                email,
                                USER_NOT_FOUND
                        )
                );
    }
}