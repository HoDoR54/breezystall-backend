package com.supplychain.user.service;

import com.supplychain.common.exception.ResourceNotFoundException;
import com.supplychain.user.entity.PlatformUser;
import com.supplychain.user.repository.UserRepository;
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