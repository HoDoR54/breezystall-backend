package com.breezystall.common.infrastructure.tenant;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TenantFilter extends OncePerRequestFilter {

    private static final List<String> PLATFORM_ONLY_PATHS = List.of(
            "/api/v1/auth/**",
            "/api/v1/platform/**",
            "/api/v1/public/**"
    );

    private final TenantResolver tenantResolver;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
                TenantContext context = tenantResolver.resolve(principal);
                if (context != null) {
                    TenantContextHolder.setContext(context);
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            // Always clear, even for platform requests, so nothing ever
            // leaks onto the next request served by a pooled thread.
            TenantContextHolder.clear();
        }
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        return PLATFORM_ONLY_PATHS.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }
}