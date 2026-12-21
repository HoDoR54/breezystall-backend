package com.breezystall.common.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI breezyStallBackendOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BreezyStall Backend API")
                        .description("REST API for the BreezyStall Backend")
                        .version("v1")
                        .contact(new Contact()
                                .name("Hpone Tauk Nyi")
                                .email("hponetaukyou@gmail.com"))
                        .license(new License()
                                .name("MIT")));
    }
}