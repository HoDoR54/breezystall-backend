package com.supplychain.platform.mail.dto.req;

import lombok.Getter;
import lombok.Setter;

/**
 * Full replacement of the mail configuration. {@code password} is optional:
 * when blank the stored password is kept, so clients can update other fields
 * without re-entering the secret. There is no way to clear the password —
 * delete the {@code mail.smtp.password} setting directly if ever needed.
 */
@Getter
@Setter
public class MailSettingsRequest {

    private Boolean enabled;

    private String host;

    private Integer port;

    private String username;

    /** Plaintext on write only — stored AES-256-GCM encrypted. */
    private String password;

    private String from;
}
