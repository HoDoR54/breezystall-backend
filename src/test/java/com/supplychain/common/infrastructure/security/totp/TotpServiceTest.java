package com.supplychain.common.infrastructure.security.totp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();


    @Test
    void generateSecret_returnsBase32Secret() {
        String secret = totpService.generateSecret();

        assertThat(secret).isNotBlank();
        // Base32 alphabet only (commons-codec emits no padding by default here).
        assertThat(secret).matches("[A-Z2-7]+=*");
    }

    @Test
    void verify_acceptsCurrentCode() {
        String secret = totpService.generateSecret();

        assertThat(totpService.verify(secret, totpService.currentCode(secret)))
                .isTrue();
    }

    @Test
    void verify_rejectsWrongCode() {
        String secret = totpService.generateSecret();
        String wrong = totpService.currentCode(secret).equals("000000")
                ? "111111"
                : "000000";

        assertThat(totpService.verify(secret, wrong)).isFalse();
    }

    @Test
    void verify_rejectsBlankInputsAndGarbageSecret() {
        String secret = totpService.generateSecret();

        assertThat(totpService.verify(secret, null)).isFalse();
        assertThat(totpService.verify(secret, "  ")).isFalse();
        assertThat(totpService.verify(null, "123456")).isFalse();
        assertThat(totpService.verify("not-base32!!!", "123456")).isFalse();
    }

    @Test
    void generateOtpAuthUri_containsSecretIssuerAndAccount() {
        String secret = totpService.generateSecret();

        String uri = totpService.generateOtpAuthUri(
                secret, "user@example.com", "SupplyChain");

        assertThat(uri).startsWith("otpauth://totp/");
        assertThat(uri).contains("secret=" + secret);
        assertThat(uri).contains("issuer=SupplyChain");
        assertThat(uri).contains("user%40example.com");
    }
}
