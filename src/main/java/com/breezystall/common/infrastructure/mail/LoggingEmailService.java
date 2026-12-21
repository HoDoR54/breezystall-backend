package com.breezystall.common.infrastructure.mail;

import lombok.extern.slf4j.Slf4j;

/**
 * Fallback used until SMTP is configured via platform settings: logs the
 * full message instead of sending. Two-factor codes and reset links are
 * readable in the application log, so auth flows work end-to-end locally.
 *
 * <p>Not a bean — {@code SmtpEmailService} is the single
 * {@link EmailService} and delegates here when mail is unconfigured.
 */
@Slf4j
public class LoggingEmailService implements EmailService {

    @Override
    public void sendEmail(
            String to,
            String subject,
            String textBody
    ) {

        log.warn(
                "Email not sent (no SMTP configured) — to={}, subject={}, body={}",
                to,
                subject,
                textBody
        );
    }


    @Override
    public void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody,
            String textBody
    ) {

        log.warn(
                "Email not sent (no SMTP configured) — to={}, subject={}, body={}, html={}",
                to,
                subject,
                textBody,
                htmlBody
        );
    }
}
