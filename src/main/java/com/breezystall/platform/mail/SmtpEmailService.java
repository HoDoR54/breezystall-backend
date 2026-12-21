package com.breezystall.platform.mail;

import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.mail.LoggingEmailService;
import com.breezystall.common.infrastructure.security.secret.AppSecretCipher;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;

/**
 * The single {@link EmailService} bean. Sends through SMTP when the platform
 * mail settings are enabled and complete; otherwise delegates to
 * {@link LoggingEmailService} so auth flows still work in development with
 * no mail server.
 *
 * <p>The {@link JavaMailSenderImpl} is built per send from the cached
 * {@link MailConfig} — config changes take effect immediately and no stale
 * connection pool is kept. Sends are infrequent (codes, reset links), so the
 * per-send cost is negligible.
 */
@Slf4j
@Service
public class SmtpEmailService implements EmailService {

    private final MailConfigProvider mailConfigProvider;
    private final LoggingEmailService loggingEmailService =
            new LoggingEmailService();


    public SmtpEmailService(MailConfigProvider mailConfigProvider) {
        this.mailConfigProvider = mailConfigProvider;
    }


    @Override
    public void sendEmail(
            String to,
            String subject,
            String textBody
    ) {

        send(to, subject, null, textBody, Map.of());
    }


    @Override
    public void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody,
            String textBody
    ) {

        send(to, subject, htmlBody, textBody, Map.of());
    }


    @Override
    public void sendHtmlEmail(
            String to,
            String subject,
            String htmlBody,
            String textBody,
            Map<String, Resource> inlineImages
    ) {

        send(to, subject, htmlBody, textBody, inlineImages);
    }


    private void send(
            String to,
            String subject,
            String htmlBody,
            String textBody,
            Map<String, Resource> inlineImages
    ) {

        MailConfig config = mailConfigProvider.current();

        if (config == null || !config.isUsable()) {
            if (htmlBody != null) {
                loggingEmailService.sendHtmlEmail(to, subject, htmlBody, textBody);
            } else {
                loggingEmailService.sendEmail(to, subject, textBody);
            }
            return;
        }

        try {
            JavaMailSenderImpl sender = buildSender(config);

            log.info(
                    "Sending email via SMTP host={}:{} username={} from={} "
                            + "to={} subject={} password={}",
                    config.host(),
                    config.port(),
                    config.username(),
                    config.from(),
                    to,
                    subject,
                    AppSecretCipher.fingerprint(config.password())
            );

            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );
            helper.setTo(to);
            helper.setFrom(InternetAddress.parse(config.from())[0]);
            helper.setSubject(subject);

            if (htmlBody == null) {
                helper.setText(textBody, false);
            } else {
                helper.setText(textBody, htmlBody);
            }

            for (Map.Entry<String, Resource> image : inlineImages.entrySet()) {
                helper.addInline(image.getKey(), image.getValue());
            }

            sender.send(message);
        } catch (Exception e) {
            // Mail failure must not break the auth flow that triggered it —
            // but it must be visible, since the user is now waiting on an
            // email that will never arrive.
            log.error(
                    "Failed to send email via SMTP to={} subject={}",
                    to,
                    subject,
                    e
            );
            throw new IllegalStateException("Failed to send email", e);
        }
    }


    private JavaMailSenderImpl buildSender(MailConfig config) {

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.host());
        sender.setPort(config.port());

        if (config.username() != null && !config.username().isBlank()) {
            sender.setUsername(config.username());
            sender.setPassword(config.password());
        }

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", String.valueOf(config.username() != null && !config.username().isBlank()));
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        return sender;
    }
}
