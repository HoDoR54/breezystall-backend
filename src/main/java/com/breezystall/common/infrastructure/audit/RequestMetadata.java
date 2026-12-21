package com.breezystall.common.infrastructure.audit;

import com.breezystall.common.shared.web.request.RequestIdConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class RequestMetadata {

    private RequestMetadata() {}

    public static HttpServletRequest current() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    public static String requestId(HttpServletRequest request) {
        if (request == null) return null;
        Object requestId = request.getAttribute(RequestIdConstants.ATTRIBUTE);
        return requestId != null ? requestId.toString() : null;
    }

    public static String ipAddress(HttpServletRequest request) {
        return request != null ? request.getRemoteAddr() : null;
    }

    public static String userAgent(HttpServletRequest request) {
        return request != null ? request.getHeader("User-Agent") : null;
    }
}