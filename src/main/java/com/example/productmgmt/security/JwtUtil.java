package com.example.productmgmt.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JwtUtil — JWT Generation and Validation Utility
 *
 * JSON Web Token (JWT) structure:
 *   [Base64URL Header].[Base64URL Payload].[Signature]
 *
 * Header  : {"alg":"HS256","typ":"JWT"}
 * Payload : {"sub":"admin","roles":["ROLE_ADMIN"],"iat":..., "exp":...}
 * Signature: HMAC-SHA256(base64(header) + "." + base64(payload), secretKey)
 *
 * Why JWT?
 *   - Stateless: The server doesn't store sessions. Every request is self-contained.
 *   - The signature ensures the token hasn't been tampered with.
 *   - The client stores the token (localStorage or memory) and sends it in every request.
 *
 * Why HMAC-SHA256 (symmetric) vs RS256 (asymmetric)?
 *   - HS256: Same key signs and verifies — simpler for single-service apps.
 *   - RS256: Private key signs, public key verifies — required for multi-service/OAuth.
 *   We use HS256 here; in microservices you'd switch to RS256.
 *
 * @Component — registers this as a Spring bean so it can be injected anywhere.
 * @Value — injects the secret key and expiry from application.properties.
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    /**
     * Secret key loaded from application.properties (app.jwt.secret).
     * Must be at least 256 bits (32 bytes) for HMAC-SHA256.
     * In production: use a secrets manager, not plaintext config.
     */
    @Value("${app.jwt.secret}")
    private String jwtSecret;

    /**
     * Token expiry in milliseconds (app.jwt.expiration-ms).
     * Default: 86400000 = 24 hours.
     */
    @Value("${app.jwt.expiration-ms}")
    private long jwtExpirationMs;

    /**
     * Builds the SecretKey from the Base64-encoded secret string.
     * Keys.hmacShaKeyFor() validates that the key is long enough for the algorithm.
     *
     * @return a javax.crypto.SecretKey suitable for HMAC-SHA256 signing.
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Generates a signed JWT for the authenticated user.
     *
     * JWT Claims set:
     *   subject (sub) : the username — the principal this token represents.
     *   roles         : list of granted authority names (e.g., "ROLE_ADMIN").
     *   issuedAt (iat): when the token was created (Unix epoch seconds).
     *   expiration (exp): when the token expires — server rejects after this.
     *
     * Jwts.builder() — fluent API from the JJWT library:
     *   .subject()    → sets the "sub" claim
     *   .claim()      → adds a custom claim to the payload
     *   .issuedAt()   → sets "iat"
     *   .expiration() → sets "exp"
     *   .signWith()   → signs with the secret key using HS256
     *   .compact()    → serializes to the final "header.payload.signature" string
     *
     * @param userDetails the authenticated user (from Spring Security)
     * @return signed JWT string
     */
    public String generateToken(UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        Date now    = new Date();
        Date expiry = new Date(now.getTime() + jwtExpirationMs);

        String token = Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();

        log.debug("Generated JWT for user '{}', expires at {}", userDetails.getUsername(), expiry);
        return token;
    }

    /**
     * Extracts the username (subject) from a JWT token string.
     * Parses and verifies the signature before reading claims.
     *
     * @param token the raw JWT string (without "Bearer " prefix)
     * @return the username embedded in the token's subject claim
     */
    public String getUsernameFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Extracts the roles list from the JWT payload.
     * The "roles" claim was added during generateToken().
     *
     * @param token the raw JWT string
     * @return list of role strings (e.g., ["ROLE_ADMIN", "ROLE_USER"])
     */
    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        Claims claims = parseClaims(token);
        return (List<String>) claims.get("roles");
    }

    /**
     * Validates a JWT token:
     *   1. Parses and verifies the HMAC-SHA256 signature.
     *   2. Checks the expiration claim (exp) — rejects expired tokens.
     *   3. Verifies the username matches the UserDetails principal.
     *
     * Each JwtException subtype corresponds to a specific validation failure:
     *   - ExpiredJwtException : token is past its expiry time
     *   - MalformedJwtException : token is structurally invalid
     *   - SignatureException : signature doesn't match (tampered token)
     *   - UnsupportedJwtException : algorithm or format not supported
     *   - IllegalArgumentException : token is null or empty
     *
     * @param token       the raw JWT string
     * @param userDetails the user to validate the token against
     * @return true if token is valid and belongs to this user, false otherwise
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            String username = getUsernameFromToken(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (ExpiredJwtException e) {
            log.warn("JWT expired: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("JWT malformed: {}", e.getMessage());
        } catch (SecurityException e) {
            log.warn("JWT signature invalid: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("JWT unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("JWT claims empty: {}", e.getMessage());
        }
        return false;
    }

    /**
     * Checks whether the token's expiration timestamp is in the past.
     *
     * @param token the raw JWT string
     * @return true if the token has expired
     */
    private boolean isTokenExpired(String token) {
        return parseClaims(token).getExpiration().before(new Date());
    }

    /**
     * Parses the JWT and returns its Claims (payload).
     * Also validates the signature — throws JwtException if invalid.
     *
     * Jwts.parser() → verifyWith(key) → build() → parseSignedClaims(token)
     * This is the JJWT 0.12.x API (older versions used parserBuilder()).
     *
     * @param token the raw JWT string
     * @return the Claims object containing all payload fields
     */
    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Returns the configured expiration duration in milliseconds. */
    public long getJwtExpirationMs() {
        return jwtExpirationMs;
    }
}
