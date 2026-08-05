package com.supplychain.common.infrastructure.audit;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.shared.type.UserType;
import com.supplychain.common.shared.web.request.RequestIdConstants;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Aspect
@Component
@Slf4j
public class AuditAspect {

    private final Map<UserType, AuditRecorder> recorders;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer paramNameDiscoverer = new DefaultParameterNameDiscoverer();

    public AuditAspect(List<AuditRecorder> recorders) {
        this.recorders = recorders.stream()
                .collect(Collectors.toMap(AuditRecorder::supports, r -> r));
    }

    @Around("@annotation(audit)")
    public Object around(ProceedingJoinPoint joinPoint, Audit audit) throws Throwable {

        long start = System.currentTimeMillis();
        Object result = null;
        Throwable failure = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable ex) {
            failure = ex;
            throw ex;
        } finally {
            recordSafely(joinPoint, audit, result, failure, System.currentTimeMillis() - start);
        }
    }

    private void recordSafely(
            ProceedingJoinPoint joinPoint,
            Audit audit,
            Object result,
            Throwable failure,
            long executionTimeMs
    ) {
        try {
            UserType userType = resolveUserType();
            if (userType == null) {
                return; // no authenticated principal — nothing to attribute this to
            }

            AuditRecorder recorder = recorders.get(userType);
            if (recorder == null) {
                log.warn("No AuditRecorder registered for user type {}", userType);
                return;
            }

            HttpServletRequest request = currentRequest();

            recorder.record(new AuditContext(
                    resolveRequestId(request),
                    resolveUserId(),
                    audit.action(),
                    audit.resource(),
                    resolveEntityId(joinPoint, audit, result),
                    resolveDescription(audit, failure),
                    failure == null,
                    request != null ? request.getRemoteAddr() : null,
                    request != null ? request.getHeader("User-Agent") : null,
                    buildMetadata(executionTimeMs)
            ));
        } catch (Exception e) {
            // audit logging must never break the actual request
            log.error("Failed to record audit entry for {}.{}", audit.resource(), audit.action(), e);
        }
    }

    private UserType resolveUserType() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getType();
        }
        return null;
    }

    private UUID resolveUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getUserId();
        }
        return null;
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String resolveRequestId(HttpServletRequest request) {
        if (request == null) return null;
        Object requestId = request.getAttribute(RequestIdConstants.ATTRIBUTE);
        return requestId != null ? requestId.toString() : null;
    }

    private UUID resolveEntityId(ProceedingJoinPoint joinPoint, Audit audit, Object result) {
        if (audit.entityId().isBlank()) return null;
        try {
            Object value = evaluateSpel(joinPoint, audit.entityId(), result);
            if (value == null) return null;
            return value instanceof UUID uuid ? uuid : UUID.fromString(value.toString());
        } catch (Exception e) {
            log.warn("Failed to resolve entityId expression '{}'", audit.entityId(), e);
            return null;
        }
    }

    private Object evaluateSpel(ProceedingJoinPoint joinPoint, String expression, Object result) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        MethodBasedEvaluationContext context = new MethodBasedEvaluationContext(
                joinPoint.getTarget(), method, joinPoint.getArgs(), paramNameDiscoverer
        );
        context.setVariable("result", result);

        Expression exp = parser.parseExpression(expression);
        return exp.getValue(context);
    }

    private String resolveDescription(Audit audit, Throwable failure) {
        if (failure == null) {
            return audit.description().isBlank() ? null : audit.description();
        }
        String base = audit.description().isBlank() ? "" : audit.description() + " — ";
        return base + failure.getClass().getSimpleName() + ": " + failure.getMessage();
    }

    private String buildMetadata(long executionTimeMs) {
        return "{\"executionTimeMs\": " + executionTimeMs + "}";
    }
}