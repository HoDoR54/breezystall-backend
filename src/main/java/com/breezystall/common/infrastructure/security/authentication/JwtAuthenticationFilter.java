package com.breezystall.common.infrastructure.security.authentication;

import com.breezystall.common.infrastructure.security.jwt.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /**
     * Authenticated self-service endpoints an account may still call while
     * {@code mustChangePassword} is set. Everything else is treated as
     * unauthenticated until the password is changed and the user logs in again.
     */
    private static final Set<String> PASSWORD_CHANGE_ALLOWED_PATHS = Set.of(
            "/api/v1/platform/auth/me",
            "/api/v1/platform/auth/change-password",
            "/api/v1/tenant/auth/me",
            "/api/v1/tenant/auth/change-password"
    );

    private final JwtConstants jwtConstants;
    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String token = extractToken(request);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            UserPrincipal principal = jwtService.extractPrincipal(token);

            if (principal.isMustChangePassword()
                    && !PASSWORD_CHANGE_ALLOWED_PATHS.contains(request.getRequestURI())) {
                throw new JwtAuthenticationException("Password change required");
            }

            authenticate(principal, request);
        } catch (JwtAuthenticationException ex) {
            SecurityContextHolder.clearContext();
            request.setAttribute(jwtConstants.JWT_EXCEPTION_ATTRIBUTE, ex);
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(UserPrincipal principal, HttpServletRequest request) {
        var authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(jwtConstants.AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(jwtConstants.BEARER_PREFIX)) {
            return null;
        }
        String token = header.substring(jwtConstants.BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}