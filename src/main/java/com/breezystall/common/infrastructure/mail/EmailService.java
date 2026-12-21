package com.breezystall.common.infrastructure.mail;

import org.springframework.core.io.Resource;

import java.util.Map;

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


    /**
     * Sends a multipart/alternative email with both an HTML and a plain-text
     * part. {@code textBody} is the fallback for clients that cannot render
     * HTML and is what gets logged when mail is unconfigured.
     */
    void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody,
            String textBody
    );


    /**
     * Same as {@link #sendHtmlEmail}, additionally embedding inline images.
     * Map keys are content IDs — reference them from the HTML as
     * {@code <img src="cid:key">}. Implementations without inline-image
     * support may ignore the map.
     */
    default void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody,
            String textBody,
            Map<String, Resource> inlineImages
    ) {

        sendHtmlEmail(to, subject, htmlBody, textBody);
    }
}
