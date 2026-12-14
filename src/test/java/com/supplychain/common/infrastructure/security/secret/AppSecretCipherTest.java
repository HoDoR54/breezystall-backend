package com.supplychain.common.infrastructure.security.secret;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppSecretCipherTest {

    private final AppSecretCipher cipher =
            new AppSecretCipher("test-secrets-key-with-entropy-0123456789");


    @Test
    void encryptDecrypt_roundTrips() {
        String encrypted = cipher.encrypt("s3cr3t-smtp-password");

        assertThat(encrypted).startsWith("enc:v1:");
        assertThat(encrypted).doesNotContain("s3cr3t");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("s3cr3t-smtp-password");
    }

    @Test
    void encrypt_producesDifferentCiphertextEachTime() {
        // Random IV — same plaintext must not produce the same ciphertext.
        assertThat(cipher.encrypt("same")).isNotEqualTo(cipher.encrypt("same"));
    }

    @Test
    void decrypt_failsWithDifferentKey() {
        String encrypted = cipher.encrypt("secret");
        AppSecretCipher other = new AppSecretCipher("a-different-key-entirely-0123456789");

        assertThatThrownBy(() -> other.decrypt(encrypted))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decrypt_rejectsNonEncryptedValue() {
        assertThatThrownBy(() -> cipher.decrypt("plaintext"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unconfiguredKey_throwsOnUse() {
        AppSecretCipher unconfigured = new AppSecretCipher("");

        assertThat(unconfigured.isConfigured()).isFalse();
        assertThatThrownBy(() -> unconfigured.encrypt("x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_SECRETS_KEY");
        assertThatThrownBy(() -> unconfigured.decrypt("enc:v1:AAAA"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void blankKey_isUnconfigured() {
        assertThat(new AppSecretCipher(null).isConfigured()).isFalse();
        assertThat(new AppSecretCipher("   ").isConfigured()).isFalse();
    }
}
