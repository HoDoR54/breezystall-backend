package com.breezystall.common.infrastructure.security.authentication;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.breezystall.common.shared.web.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JwtConstants jwtConstants;
    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {

        String message = resolveMessage(request, authException);

        ErrorResponse body = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .errorCode("AUTHENTICATION_REQUIRED")
                .build();

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }

    private String resolveMessage(HttpServletRequest request, AuthenticationException authException) {
        Object attribute = request.getAttribute(jwtConstants.JWT_EXCEPTION_ATTRIBUTE);
        if (attribute instanceof JwtAuthenticationException jwtEx) {
            return jwtEx.getMessage();
        }
        return authException.getMessage() != null
                ? authException.getMessage()
                : "Authentication is required to access this resource";
    }
}