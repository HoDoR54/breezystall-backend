package com.supplychain.platform.mail;

/**
 * Keys under which SMTP configuration lives in {@code platform_settings}.
 * Values are plain text except {@link #PASSWORD}, which is stored encrypted
 * by {@code AppSecretCipher}.
 */
public final class MailSettingKeys {

    public static final String ENABLED = "mail.enabled";
    public static final String SMTP_HOST = "mail.smtp.host";
    public static final String SMTP_PORT = "mail.smtp.port";
    public static final String SMTP_USERNAME = "mail.smtp.username";
    public static final String SMTP_PASSWORD = "mail.smtp.password";
    public static final String FROM = "mail.from";


    private MailSettingKeys() {
    }
}
