package com.breezystall.platform.mail.dto.res;

/**
 * Mail configuration as exposed by the API. The password is never returned —
 * {@code passwordConfigured} tells the client whether one is stored.
 */
public record MailSettingsResponse(
        boolean enabled,
        String host,
        Integer port,
        String username,
        String from,
        boolean passwordConfigured
) {
}
