package com.breezystall.common.infrastructure.storage.file;

import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FileUrlJacksonConfig {

    @Bean
    public SimpleModule fileUrlModule(FileUrlResolver fileUrlResolver) {
        SimpleModule module = new SimpleModule("file-url");
        module.setSerializerModifier(new FileUrlSerializerModifier(fileUrlResolver));
        return module;
    }
}
