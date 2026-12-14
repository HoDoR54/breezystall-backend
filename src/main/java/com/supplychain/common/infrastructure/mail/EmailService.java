package com.supplychain.common.infrastructure.mail;

/**
 * Outbound email abstraction. The single implementation,
 * {@code SmtpEmailService}, sends through the platform-configured SMTP
 * server and falls back to logging the full message when mail is not
 * configured — so auth flows work end-to-end in development with no mail
 * server.
 */
public interface EmailService {

    void sendEmail(
            String to,
            String subject,
            String textBody
    );
}
