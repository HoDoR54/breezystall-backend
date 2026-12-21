package com.breezystall.common.infrastructure.security.token;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class TokenHashService {


    public String hash(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");


            byte[] hash =
                    digest.digest(
                            token.getBytes(StandardCharsets.UTF_8)
                    );


            return HexFormat.of()
                    .formatHex(hash);


        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to hash token",
                    e
            );
        }
    }
}