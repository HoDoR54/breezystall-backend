package com.breezystall.common.infrastructure.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Renders HTML email templates from {@code mail/templates/} on the classpath.
 * Placeholders use mustache-style syntax:
 *
 * <ul>
 *   <li>{@code {{name}}} — HTML-escaped value, safe for text and attribute contexts</li>
 *   <li>{@code {{{name}}}} — raw value, for pre-rendered markup such as links</li>
 * </ul>
 */
@Slf4j
@Component
public class EmailTemplateRenderer {

    private static final String TEMPLATE_DIR = "mail/templates/";


    public String render(
            String templateName,
            Map<String, String> variables
    ) {

        String template = load(templateName);

        for (Map.Entry<String, String> entry : variables.entrySet()) {
            String value = entry.getValue() == null ? "" : entry.getValue();
            template = template.replace(
                    "{{{" + entry.getKey() + "}}}",
                    value
            );
            template = template.replace(
                    "{{" + entry.getKey() + "}}",
                    HtmlUtils.htmlEscape(value)
            );
        }

        return template;
    }


    private String load(String templateName) {

        ClassPathResource resource = new ClassPathResource(
                TEMPLATE_DIR + templateName + ".html"
        );

        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Email template not found: " + templateName, e
            );
        }
    }
}
