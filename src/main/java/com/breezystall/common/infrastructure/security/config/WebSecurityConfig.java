package com.breezystall.common.infrastructure.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private static final String[] PUBLIC_DOC_ENDPOINTS = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/health"
    };

    private static final String[] PUBLIC_API_ENDPOINTS = {
            "/api/v1/public/**"
    };

    @Bean
    @Order(1)
    public SecurityFilterChain publicDocsFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher(PUBLIC_DOC_ENDPOINTS)
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());

        return http.build();
    }

    /**
     * Unauthenticated read-only API for the public landing page, plus the
     * self-service signup POST. Kept as its own chain so every other non-GET
     * method on these paths is denied outright rather than falling through to
     * an authenticated chain.
     */
    @Bean
    @Order(4)
    public SecurityFilterChain publicApiFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher(PUBLIC_API_ENDPOINTS)
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/signup").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/demo-requests").permitAll()
                        .anyRequest().denyAll()
                );

        return http.build();
    }
}
