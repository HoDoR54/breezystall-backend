package com.breezystall.tenant.auth.security;

import com.breezystall.common.infrastructure.security.authentication.JwtAuthenticationEntryPoint;
import com.breezystall.common.infrastructure.security.authentication.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Guards {@code /api/v1/tenant/**}.
 *
 * <p>Without this chain those paths match no {@code SecurityFilterChain}: the
 * public chain is restricted to the documentation endpoints and the platform
 * chain to {@code /api/v1/platform/**}, so the JWT filter would never run, the
 * tenant context would never be resolved, and every query would silently hit
 * the master database.
 *
 * <p>Authentication is reuse-only — tokens are issued by the login endpoint in
 * {@code TenantAuthController} and verified here by the shared
 * {@link JwtAuthenticationFilter}. There is no {@code DaoAuthenticationProvider}
 * for tenants: credentials live in per-tenant databases, which cannot back a
 * single shared {@code UserDetailsService}.
 */
@Configuration
@RequiredArgsConstructor
public class TenantSecurityConfig {

    private static final String[] TENANT_PUBLIC_ENDPOINTS = {
            "/api/v1/tenant/auth/login",
            "/api/v1/tenant/auth/refresh",
            "/api/v1/tenant/auth/logout",
            "/api/v1/tenant/auth/forgot-password",
            "/api/v1/tenant/auth/reset-password",
            // Dual-mode: permitAll so the unauthenticated login challenge works;
            // the JWT filter still populates the principal when an access token
            // is present, which is how the authenticated enrollment path runs.
            "/api/v1/tenant/auth/two-factor/request",
            "/api/v1/tenant/auth/two-factor/verify"
    };

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;


    @Bean
    @Order(3)
    public SecurityFilterChain tenantSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/v1/tenant/**")
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(TENANT_PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
