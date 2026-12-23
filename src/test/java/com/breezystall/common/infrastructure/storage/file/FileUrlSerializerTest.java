package com.breezystall.common.infrastructure.storage.file;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileUrlSerializerTest {

    private final FileUrlResolver fileUrlResolver = mock(FileUrlResolver.class);
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new SimpleModule()
                    .setSerializerModifier(new FileUrlSerializerModifier(fileUrlResolver)));

    @Test
    void fileUrlAnnotation_replacesKeyWithResolvedUrl() throws Exception {
        Instant expiresAt = Instant.parse("2026-12-23T10:15:00Z");
        when(fileUrlResolver.resolve("tenant/files/avatar.png"))
                .thenReturn(new ResolvedFileUrl("https://r2.example/signed", expiresAt));
        when(fileUrlResolver.resolve("tenant/files/logo.png"))
                .thenReturn(new ResolvedFileUrl("https://r2.example/logo", expiresAt));
        when(fileUrlResolver.resolve("record-key"))
                .thenReturn(new ResolvedFileUrl("https://r2.example/record", expiresAt));

        JsonNode beanJson = objectMapper.readTree(
                objectMapper.writeValueAsString(new ExampleResponse()));
        JsonNode recordJson = objectMapper.readTree(
                objectMapper.writeValueAsString(new ExampleRecord("record-key", "id-1")));

        assertThat(beanJson.get("imageUrl").asText())
                .isEqualTo("https://r2.example/signed");
        assertThat(beanJson.has("imageKey")).isFalse();
        assertThat(beanJson.get("logoUrl").asText())
                .isEqualTo("https://r2.example/logo");
        assertThat(beanJson.get("idempotencyKey").asText()).isEqualTo("keep-me");

        assertThat(recordJson.get("imageUrl").asText())
                .isEqualTo("https://r2.example/record");
        assertThat(recordJson.has("imageKey")).isFalse();
    }

    private static class ExampleResponse {

        @FileUrl
        private String imageKey = "tenant/files/avatar.png";

        @FileUrl(name = "logoUrl")
        private String logoKey = "tenant/files/logo.png";

        private String idempotencyKey = "keep-me";

        public String getImageKey() {
            return imageKey;
        }

        public String getLogoKey() {
            return logoKey;
        }

        public String getIdempotencyKey() {
            return idempotencyKey;
        }
    }

    private record ExampleRecord(
            @FileUrl String imageKey,
            String id
    ) {
    }
}
