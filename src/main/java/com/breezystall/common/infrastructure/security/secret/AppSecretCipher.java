package com.breezystall.common.infrastructure.security.secret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM encryption for secrets stored in the database (e.g. the SMTP
 * password in {@code platform_settings}). The key is derived by SHA-256 over
 * the {@code APP_SECRETS_KEY} env var, so the same env value works across
 * environments without key-management infrastructure.
 *
 * <p>Ciphertext format: {@code enc:v1:<base64(iv || ciphertext+tag)>}. The
 * version prefix leaves room to rotate algorithms later.
 */
@Component
public class AppSecretCipher {

    private static final String PREFIX = "enc:v1:";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;

    private final byte[] key;


    public AppSecretCipher(
            @Value("${APP_SECRETS_KEY:}") String secretsKey
    ) {

        if (secretsKey == null || secretsKey.isBlank()) {
            this.key = null;
        } else {
            try {
                this.key = MessageDigest.getInstance("SHA-256")
                        .digest(secretsKey.getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Failed to derive secrets key",
                        e
                );
            }
        }
    }


    public boolean isConfigured() {
        return key != null;
    }


    /**
     * Non-reversible identifier for a secret — safe to log. Shows length and
     * the first/last two characters so a wrong value can be spotted without
     * exposing the credential.
     */
    public static String fingerprint(String secret) {

        if (secret == null) {
            return "null";
        }
        if (secret.length() <= 4) {
            return "len=" + secret.length();
        }
        return "len=" + secret.length()
                + " " + secret.substring(0, 2)
                + "…" + secret.substring(secret.length() - 2);
    }


    public String encrypt(String plaintext) {

        requireKey();

        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv)
            );

            byte[] ciphertext = cipher.doFinal(
                    plaintext.getBytes(StandardCharsets.UTF_8)
            );

            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt secret", e);
        }
    }


    public String decrypt(String stored) {

        requireKey();

        if (stored == null || !stored.startsWith(PREFIX)) {
            throw new IllegalArgumentException(
                    "Value is not an encrypted secret"
            );
        }

        try {
            byte[] combined = Base64.getDecoder().decode(
                    stored.substring(PREFIX.length())
            );

            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(combined, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv)
            );

            return new String(
                    cipher.doFinal(ciphertext),
                    StandardCharsets.UTF_8
            );
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decrypt secret", e);
        }
    }


    private void requireKey() {
        if (key == null) {
            throw new IllegalStateException(
                    "APP_SECRETS_KEY is not configured — cannot handle encrypted secrets"
            );
        }
    }
}
