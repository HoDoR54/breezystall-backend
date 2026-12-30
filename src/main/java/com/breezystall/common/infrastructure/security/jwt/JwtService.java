package com.breezystall.common.infrastructure.security.jwt;

import com.breezystall.common.infrastructure.security.authentication.JwtAuthenticationException;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.shared.type.UserType;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String CLAIM_ROLE_ID = "roleId";
    private static final String CLAIM_TENANT_ID = "tenantId";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_ENABLED = "enabled";
    private static final String CLAIM_MUST_CHANGE_PASSWORD = "mustChangePassword";
    private static final String CLAIM_PERMISSIONS = "permissions";

    private static final String TOKEN_PURPOSE_CLAIM = "purpose";
    private static final String PURPOSE_ACCESS = "access";
    private static final String PURPOSE_REFRESH = "refresh";
    private static final String PURPOSE_TWO_FACTOR = "two_factor";


    private final JwtProperties jwtProperties;

    private SecretKey signingKey;


    @PostConstruct
    void init() {
        signingKey =
                Keys.hmacShaKeyFor(
                        jwtProperties
                                .getSecret()
                                .getBytes(StandardCharsets.UTF_8)
                );
    }


    public String generateAccessToken(
            UserPrincipal principal
    ) {

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(principal.getUserId().toString())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(
                        Date.from(
                                now.plus(
                                        jwtProperties
                                                .getAccessTokenExpiration()
                                )
                        )
                )
                .claim(
                        TOKEN_PURPOSE_CLAIM,
                        PURPOSE_ACCESS
                )
                .claim(
                        CLAIM_EMAIL,
                        principal.getEmail()
                )
                .claim(
                        CLAIM_ROLE_ID,
                        principal.getRoleId() != null
                                ? principal.getRoleId().toString()
                                : null
                )
                .claim(
                        CLAIM_TENANT_ID,
                        principal.getTenantId() != null
                                ? principal.getTenantId().toString()
                                : null
                )
                .claim(
                        CLAIM_TYPE,
                        principal.getType().name()
                )
                .claim(
                        CLAIM_ENABLED,
                        principal.isEnabled()
                )
                .claim(
                        CLAIM_MUST_CHANGE_PASSWORD,
                        principal.isMustChangePassword()
                )
                .claim(
                        CLAIM_PERMISSIONS,
                        List.copyOf(principal.getPermissions())
                )
                .signWith(signingKey)
                .compact();
    }


    public String generateRefreshToken(
            UserPrincipal principal
    ) {

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(principal.getUserId().toString())
                // jti makes every issued token unique: without it, two
                // refreshes within the same second produce identical JWTs and
                // the second insert violates uc_platform_refresh_tokens_token_hash.
                .id(UUID.randomUUID().toString())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(
                        Date.from(
                                now.plus(
                                        jwtProperties
                                                .getRefreshTokenExpiration()
                                )
                        )
                )
                .claim(
                        TOKEN_PURPOSE_CLAIM,
                        PURPOSE_REFRESH
                )
                .signWith(signingKey)
                .compact();
    }


    /**
     * Short-lived token issued after a successful password check when the
     * account requires a second factor. Carries only the user and tenant ids —
     * no permissions — so it cannot be replayed as an access token.
     */
    public String generateTwoFactorToken(
            UUID userId,
            UUID tenantId
    ) {

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .id(UUID.randomUUID().toString())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(
                        Date.from(
                                now.plus(
                                        jwtProperties
                                                .getTwoFactorTokenExpiration()
                                )
                        )
                )
                .claim(
                        TOKEN_PURPOSE_CLAIM,
                        PURPOSE_TWO_FACTOR
                )
                .claim(
                        CLAIM_TENANT_ID,
                        tenantId != null
                                ? tenantId.toString()
                                : null
                )
                .signWith(signingKey)
                .compact();
    }


    public Claims extractTwoFactorClaims(
            String token
    ) {

        Claims claims = extractClaims(token);


        if (!PURPOSE_TWO_FACTOR.equals(
                claims.get(
                        TOKEN_PURPOSE_CLAIM,
                        String.class
                )
        )) {

            throw new JwtAuthenticationException(
                    "Token is not a two-factor token"
            );
        }


        return claims;
    }


    public void validate(
            String token
    ) {
        extractClaims(token);
    }


    public boolean isExpired(
            String token
    ) {

        try {
            return extractClaims(token)
                    .getExpiration()
                    .before(new Date());

        } catch (JwtAuthenticationException ex) {
            return true;
        }
    }


    public String extractSubject(
            String token
    ) {
        return extractClaims(token)
                .getSubject();
    }


    public Claims extractClaims(
            String token
    ) {

        if (token == null || token.isBlank()) {
            throw new JwtAuthenticationException(
                    "Token must not be blank"
            );
        }


        try {

            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();


        } catch (ExpiredJwtException ex) {

            throw new JwtAuthenticationException(
                    "Token has expired",
                    ex
            );

        } catch (MalformedJwtException ex) {

            throw new JwtAuthenticationException(
                    "Token is malformed",
                    ex
            );

        } catch (SignatureException ex) {

            throw new JwtAuthenticationException(
                    "Token signature is invalid",
                    ex
            );

        } catch (UnsupportedJwtException ex) {

            throw new JwtAuthenticationException(
                    "Token is unsupported",
                    ex
            );

        } catch (IllegalArgumentException ex) {

            throw new JwtAuthenticationException(
                    "Token is invalid",
                    ex
            );
        }
    }


    @SuppressWarnings("unchecked")
    public UserPrincipal extractPrincipal(
            String token
    ) {

        Claims claims = extractClaims(token);


        if (!PURPOSE_ACCESS.equals(
                claims.get(
                        TOKEN_PURPOSE_CLAIM,
                        String.class
                )
        )) {
            throw new JwtAuthenticationException(
                    "Token is not an access token"
            );
        }


        String tenantIdClaim =
                claims.get(
                        CLAIM_TENANT_ID,
                        String.class
                );

        String roleIdClaim =
                claims.get(
                        CLAIM_ROLE_ID,
                        String.class
                );

        List<String> permissionsClaim =
                claims.get(
                        CLAIM_PERMISSIONS,
                        List.class
                );


        return UserPrincipal.builder()
                .userId(
                        UUID.fromString(
                                claims.getSubject()
                        )
                )
                .roleId(
                        roleIdClaim != null
                                ? UUID.fromString(roleIdClaim)
                                : null
                )
                .tenantId(
                        tenantIdClaim != null
                                ? UUID.fromString(tenantIdClaim)
                                : null
                )
                .email(
                        claims.get(
                                CLAIM_EMAIL,
                                String.class
                        )
                )
                .type(
                        UserType.valueOf(
                                claims.get(
                                        CLAIM_TYPE,
                                        String.class
                                )
                        )
                )
                .enabled(
                        Boolean.TRUE.equals(
                                claims.get(
                                        CLAIM_ENABLED,
                                        Boolean.class
                                )
                        )
                )
                .mustChangePassword(
                        Boolean.TRUE.equals(
                                claims.get(
                                        CLAIM_MUST_CHANGE_PASSWORD,
                                        Boolean.class
                                )
                        )
                )
                .permissions(
                        permissionsClaim != null
                                ? Set.copyOf(permissionsClaim)
                                : Set.of()
                )
                .build();
    }


    public Claims extractRefreshTokenClaims(
            String token
    ) {

        Claims claims = extractClaims(token);


        if (!PURPOSE_REFRESH.equals(
                claims.get(
                        TOKEN_PURPOSE_CLAIM,
                        String.class
                )
        )) {

            throw new JwtAuthenticationException(
                    "Token is not a refresh token"
            );
        }


        return claims;
    }


    public long getAccessTokenExpirationSeconds() {

        return jwtProperties
                .getAccessTokenExpiration()
                .toSeconds();
    }


    public long getRefreshTokenExpirationSeconds() {

        return jwtProperties
                .getRefreshTokenExpiration()
                .toSeconds();
    }
}