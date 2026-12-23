package com.breezystall.common.infrastructure.storage.file;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;

public class FileUrlSerializer extends JsonSerializer<Object> {

    private final FileUrlResolver fileUrlResolver;

    public FileUrlSerializer(FileUrlResolver fileUrlResolver) {
        this.fileUrlResolver = fileUrlResolver;
    }

    @Override
    public void serialize(
            Object value,
            JsonGenerator generator,
            SerializerProvider serializers
    ) throws IOException {

        if (!(value instanceof String key) || !key.matches(".*\\S.*")) {
            generator.writeNull();
            return;
        }

        ResolvedFileUrl resolved = fileUrlResolver.resolve(key);
        if (resolved == null) {
            generator.writeNull();
            return;
        }

        generator.writeString(resolved.url());
    }
}
