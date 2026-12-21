package com.breezystall.common.infrastructure.security.totp;

import com.eatthepath.otp.TimeBasedOneTimePasswordGenerator;
import org.apache.commons.codec.binary.Base32;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/**
 * TOTP (RFC 6238) secrets and code verification for the
 * GOOGLE_AUTHENTICATOR two-factor channel. Secrets are Base32 strings; codes
 * are compared against the current step plus one step on either side to
 * tolerate clock drift and in-flight requests.
 */
@Service
public class TotpService {

    private static final int SECRET_BYTES = 20;
    private static final int CODE_DIGITS = 6;
    private static final Duration TIME_STEP = Duration.ofSeconds(30);
    private static final int ALLOWED_STEP_OFFSET = 1;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Base32 base32 = new Base32();
    private final TimeBasedOneTimePasswordGenerator generator =
            new TimeBasedOneTimePasswordGenerator(TIME_STEP, CODE_DIGITS);


    /** Generates a new Base32-encoded TOTP secret. */
    public String generateSecret() {

        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);

        return base32.encodeToString(bytes);
    }


    /** Builds the otpauth:// URI an authenticator app scans. */
    public String generateOtpAuthUri(
            String secret,
            String accountName,
            String issuer
    ) {

        return "otpauth://totp/%s:%s?secret=%s&issuer=%s&digits=%d&period=%d"
                .formatted(
                        urlEncode(issuer),
                        urlEncode(accountName),
                        secret,
                        urlEncode(issuer),
                        CODE_DIGITS,
                        TIME_STEP.toSeconds()
                );
    }


    /**
     * Whether {@code code} is a valid TOTP for {@code base32Secret} right now,
     * allowing one 30-second step of clock drift in either direction.
     */
    public boolean verify(
            String base32Secret,
            String code
    ) {

        if (base32Secret == null || base32Secret.isBlank()
                || code == null || code.isBlank()) {
            return false;
        }

        try {
            SecretKey key = new SecretKeySpec(
                    base32.decode(base32Secret),
                    generator.getAlgorithm()
            );

            Instant now = Instant.now();
            long stepNanos = TIME_STEP.toNanos();

            for (int offset = -ALLOWED_STEP_OFFSET;
                 offset <= ALLOWED_STEP_OFFSET;
                 offset++) {

                Instant candidate =
                        now.plusNanos(offset * stepNanos);

                String expected =
                        generator.generateOneTimePasswordString(key, candidate);

                if (expected.equals(code.trim())) {
                    return true;
                }
            }

            return false;

        } catch (Exception ex) {
            return false;
        }
    }


    /** Generates the current valid code — used by tests to exercise verify(). */
    public String currentCode(String base32Secret) {

        try {
            SecretKey key = new SecretKeySpec(
                    base32.decode(base32Secret),
                    generator.getAlgorithm()
            );

            return generator.generateOneTimePasswordString(key, Instant.now());

        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate TOTP code", ex);
        }
    }


    private String urlEncode(String value) {

        return java.net.URLEncoder
                .encode(value, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
