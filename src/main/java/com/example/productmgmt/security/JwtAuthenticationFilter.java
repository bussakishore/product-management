package com.example.productmgmt.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JwtAuthenticationFilter — JWT Validation Servlet Filter
 *
 * This filter runs on EVERY incoming HTTP request (OncePerRequestFilter guarantees
 * exactly one execution per request, even in include/forward scenarios).
 *
 * It intercepts the request BEFORE Spring Security's authorization checks, extracts
 * the JWT from the Authorization header, validates it, and if valid, populates the
 * Spring SecurityContext with the authenticated user's details.
 *
 * Request processing pipeline (simplified):
 *   HTTP Request
 *     → JwtAuthenticationFilter  ← this class
 *     → UsernamePasswordAuthenticationFilter
 *     → SecurityInterceptor (checks authorization)
 *     → Controller method
 *
 * SecurityContext:
 *   Spring Security uses a ThreadLocal SecurityContext to hold authentication
 *   information for the duration of the request. Setting the authentication here
 *   makes the user "logged in" for all downstream processing.
 *
 * OncePerRequestFilter:
 *   Extends GenericFilterBean and ensures doFilterInternal() is called exactly once
 *   per request, regardless of how many times the request is dispatched internally.
 *
 * @Component — Spring detects and registers this as a bean; SecurityConfig will
 *   explicitly add it to the filter chain at the right position.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    /** Header name per RFC 7235 / OAuth 2.0 Bearer Token standard */
    private static final String AUTH_HEADER = "Authorization";
    /** Prefix per RFC 6750 — the token follows the single space after "Bearer" */
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    /**
     * Constructor injection — both dependencies are required.
     * Spring auto-wires because there is exactly one constructor.
     */
    public JwtAuthenticationFilter(JwtUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    /**
     * Core filter logic — executed once per HTTP request.
     *
     * Algorithm:
     *   1. Extract the JWT from the "Authorization: Bearer <token>" header.
     *   2. If no token is present → continue the filter chain (unauthenticated).
     *   3. Extract the username from the token's subject claim.
     *   4. Load UserDetails from the database/memory by username.
     *   5. Validate the token (signature, expiry, username match).
     *   6. If valid → build an Authentication object and put it in SecurityContext.
     *   7. Call filterChain.doFilter() to pass the request to the next filter/servlet.
     *
     * Important: Only set authentication if the SecurityContext is currently empty.
     * If another filter already authenticated the user, we don't overwrite it.
     *
     * @param request     the incoming HTTP request
     * @param response    the outgoing HTTP response
     * @param filterChain the remaining filter chain to invoke
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = extractTokenFromRequest(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                String username = jwtUtil.getUsernameFromToken(token);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (jwtUtil.validateToken(token, userDetails)) {
                    // Build authorities from the JWT "roles" claim rather than reloading from DB.
                    // This avoids an extra DB call and uses the roles that were embedded at login.
                    List<SimpleGrantedAuthority> authorities = jwtUtil.getRolesFromToken(token)
                            .stream()
                            .map(SimpleGrantedAuthority::new)
                            .collect(Collectors.toList());

                    /*
                     * UsernamePasswordAuthenticationToken(principal, credentials, authorities)
                     *   - 3-arg constructor marks the token as authenticated (isAuthenticated=true).
                     *   - 2-arg constructor marks as NOT authenticated (used during the login process).
                     * credentials = null: we don't need/store the password after authentication.
                     */
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(userDetails, null, authorities);

                    // WebAuthenticationDetails attaches IP address and session ID to the auth object.
                    // Useful for audit logging and security monitoring.
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // Place the Authentication into the current thread's SecurityContext.
                    // Downstream filters and the controller can now call:
                    //   SecurityContextHolder.getContext().getAuthentication()
                    SecurityContextHolder.getContext().setAuthentication(authToken);

                    log.debug("Authenticated user '{}' via JWT for URI: {}", username, request.getRequestURI());
                }
            } catch (Exception e) {
                // Log but don't rethrow — let Spring Security's access control
                // reject the request with 401 Unauthorized naturally.
                log.warn("JWT authentication failed for URI {}: {}", request.getRequestURI(), e.getMessage());
            }
        }

        // Always continue the filter chain — security enforcement happens later
        filterChain.doFilter(request, response);
    }

    /**
     * Extracts the raw JWT string from the Authorization header.
     *
     * Expected header format: "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
     * StringUtils.hasText() returns false for null, empty, and whitespace-only strings.
     *
     * @param request the HTTP request
     * @return the raw token string without "Bearer " prefix, or null if absent/malformed
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader(AUTH_HEADER);
        if (StringUtils.hasText(authHeader) && authHeader.startsWith(BEARER_PREFIX)) {
            return authHeader.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
