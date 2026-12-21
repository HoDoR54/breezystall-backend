package com.breezystall.common.infrastructure.security.authorization;

import org.aopalliance.intercept.MethodInvocation;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.lang.reflect.Method;
import java.util.function.Supplier;

public class RequirePermissionAuthorizationManager implements AuthorizationManager<MethodInvocation> {

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, MethodInvocation invocation) {
        RequirePermission requirePermission = findAnnotation(invocation);

        if (requirePermission == null) {
            return null;
        }

        boolean granted = hasPermissions(authentication.get(), requirePermission.value());
        return new AuthorizationDecision(granted);
    }

    private RequirePermission findAnnotation(MethodInvocation invocation) {
        Method method = invocation.getMethod();

        RequirePermission onMethod = AnnotatedElementUtils.findMergedAnnotation(method, RequirePermission.class);
        if (onMethod != null) {
            return onMethod;
        }

        Class<?> targetClass = invocation.getThis() != null
                ? invocation.getThis().getClass()
                : method.getDeclaringClass();

        return AnnotatedElementUtils.findMergedAnnotation(targetClass, RequirePermission.class);
    }

    private boolean hasPermissions(Authentication authentication, String[] requiredPermissions) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (String requiredPermission : requiredPermissions) {
            boolean found = false;
            for (GrantedAuthority authority : authentication.getAuthorities()) {
                if (requiredPermission.equals(authority.getAuthority())) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }
}