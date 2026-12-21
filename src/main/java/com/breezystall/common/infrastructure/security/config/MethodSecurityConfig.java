package com.breezystall.common.infrastructure.security.config;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.infrastructure.security.authorization.RequirePermissionAuthorizationManager;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.Advisor;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.Pointcuts;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.method.AuthorizationInterceptorsOrder;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;

@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig {

    @Bean
    static AnnotationTemplateExpressionDefaults templateExpressionDefaults() {
        return new AnnotationTemplateExpressionDefaults();
    }

    @Bean
    static Advisor requirePermissionAuthorizationAdvisor() {
        Pointcut pointcut = Pointcuts.union(
                AnnotationMatchingPointcut.forMethodAnnotation(RequirePermission.class),
                AnnotationMatchingPointcut.forClassAnnotation(RequirePermission.class)
        );

        AuthorizationManager<MethodInvocation> authorizationManager =
                new RequirePermissionAuthorizationManager();

        AuthorizationManagerBeforeMethodInterceptor interceptor =
                new AuthorizationManagerBeforeMethodInterceptor(pointcut, authorizationManager);
        interceptor.setOrder(AuthorizationInterceptorsOrder.PRE_AUTHORIZE.getOrder());
        return interceptor;
    }
}