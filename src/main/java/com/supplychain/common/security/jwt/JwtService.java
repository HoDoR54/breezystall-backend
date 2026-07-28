package com.supplychain.common.security.jwt;

import com.supplychain.common.security.authentication.JwtAuthenticationException;
import com.supplychain.common.security.authentication.UserPrincipal;
import com.supplychain.common.type.UserType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String CLAIM_ROLE_ID = "roleId";
    private static final String CLAIM_TENANT_ID = "tenantId";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_ENABLED = "enabled";
    private static final String TOKEN_PURPOSE_CLAIM = "purpose";
    private static final String PURPOSE_ACCESS = "access";
    private static final String PURPOSE_REFRESH = "refresh";

    private final JwtProperties jwtProperties;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        signingKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(principal.getUserId().toString())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(jwtProperties.getAccessTokenExpiration())))
                .claim(TOKEN_PURPOSE_CLAIM, PURPOSE_ACCESS)
                .claim(CLAIM_EMAIL, principal.getEmail())
                .claim(CLAIM_ROLE_ID, principal.getRoleId() != null ? principal.getRoleId().toString() : null)
                .claim(CLAIM_TENANT_ID, principal.getTenantId() != null ? principal.getTenantId().toString() : null)
                .claim(CLAIM_TYPE, principal.getType().name())
                .claim(CLAIM_ENABLED, principal.isEnabled())
                .signWith(signingKey)
                .compact();
    }

    public String generateRefreshToken(UserPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(principal.getUserId().toString())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(jwtProperties.getRefreshTokenExpiration())))
                .claim(TOKEN_PURPOSE_CLAIM, PURPOSE_REFRESH)
                .signWith(signingKey)
                .compact();
    }

    public void validate(String token) {
        extractClaims(token);
    }

    public boolean isExpired(String token) {
        try {
            return extractClaims(token).getExpiration().before(new Date());
        } catch (JwtAuthenticationException ex) {
            // A token that fails to parse is treated as expired/unusable.
            return true;
        }
    }

    public String extractSubject(String token) {
        return extractClaims(token).getSubject();
    }

    public Claims extractClaims(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtAuthenticationException("Token must not be blank");
        }
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            throw new JwtAuthenticationException("Token has expired", ex);
        } catch (MalformedJwtException ex) {
            throw new JwtAuthenticationException("Token is malformed", ex);
        } catch (SignatureException ex) {
            throw new JwtAuthenticationException("Token signature is invalid", ex);
        } catch (UnsupportedJwtException ex) {
            throw new JwtAuthenticationException("Token is unsupported", ex);
        } catch (IllegalArgumentException ex) {
            throw new JwtAuthenticationException("Token is invalid", ex);
        }
    }

    public UserPrincipal extractPrincipal(String token) {
        Claims claims = extractClaims(token);

        if (!PURPOSE_ACCESS.equals(claims.get(TOKEN_PURPOSE_CLAIM, String.class))) {
            throw new JwtAuthenticationException("Token is not an access token");
        }

        String tenantIdClaim = claims.get(CLAIM_TENANT_ID, String.class);
        String roleIdClaim = claims.get(CLAIM_ROLE_ID, String.class);

        return UserPrincipal.builder()
                .userId(UUID.fromString(claims.getSubject()))
                .roleId(roleIdClaim != null ? UUID.fromString(roleIdClaim) : null)
                .tenantId(tenantIdClaim != null ? UUID.fromString(tenantIdClaim) : null)
                .email(claims.get(CLAIM_EMAIL, String.class))
                .type(UserType.valueOf(claims.get(CLAIM_TYPE, String.class)))
                .enabled(Boolean.TRUE.equals(claims.get(CLAIM_ENABLED, Boolean.class)))
                .build();
    }

}