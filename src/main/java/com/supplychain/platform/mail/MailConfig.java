package com.supplychain.platform.mail;

/**
 * Resolved SMTP configuration with the password already decrypted. Never
 * leaves the server — the API exposes {@code MailSettingsResponse} instead.
 */
public record MailConfig(
        boolean enabled,
        String host,
        int port,
        String username,
        String password,
        String from
) {

    public boolean isUsable() {
        return enabled
                && host != null && !host.isBlank()
                && from != null && !from.isBlank();
    }
}
