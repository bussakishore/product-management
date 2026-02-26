package com.example.productmgmt.controller;

import com.example.productmgmt.dto.ApiResponse;
import com.example.productmgmt.dto.LoginRequest;
import com.example.productmgmt.dto.LoginResponse;
import com.example.productmgmt.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * AuthController — Authentication REST Endpoints
 *
 * Provides the login endpoint that exchanges credentials for a JWT token.
 * All endpoints here are public (no authentication required) — configured
 * in SecurityConfig: .requestMatchers("/api/auth/**").permitAll()
 *
 * Authentication flow:
 *   1. Client POSTs username + password to /api/auth/login.
 *   2. AuthenticationManager.authenticate() triggers:
 *      a. UserDetailsService.loadUserByUsername(username)
 *      b. PasswordEncoder.matches(rawPassword, storedHash)
 *   3. On success → JwtUtil.generateToken() creates a signed JWT.
 *   4. JWT is returned to client in LoginResponse.
 *   5. Client stores JWT and sends it on future requests:
 *      Authorization: Bearer <token>
 *
 * @Tag — Springdoc groups these endpoints under "Authentication" in Swagger UI.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login and token management")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil               = jwtUtil;
    }

    /**
     * POST /api/auth/login — Authenticate and obtain a JWT.
     *
     * @Valid — triggers Bean Validation on LoginRequest before the method body runs.
     *   Blank username or password → 400 Bad Request via GlobalExceptionHandler.
     *
     * AuthenticationManager.authenticate():
     *   Input:  UsernamePasswordAuthenticationToken(username, password)
     *     → 2-arg constructor = "not yet authenticated"
     *   Output: fully populated Authentication object (with UserDetails + authorities)
     *     → throws AuthenticationException (BadCredentialsException, etc.) on failure
     *
     * BadCredentialsException — thrown when username not found or password mismatch.
     *   We catch it here to return a clean 401 JSON response instead of Spring's
     *   default redirect or HTML error page.
     *
     * @param loginRequest the username and password from the request body
     * @return 200 OK with JWT in LoginResponse, or 401 with error message
     */
    @PostMapping("/login")
    @Operation(
        summary = "Login and obtain JWT token",
        description = "Authenticate with username and password. Returns a signed JWT for use in the Authorization header."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Login successful — JWT returned"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest) {

        log.info("Login attempt for user: '{}'", loginRequest.getUsername());

        try {
            // Delegate to Spring Security's authentication machinery.
            // This calls UserDetailsService.loadUserByUsername() and checks the password.
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()
                    )
            );

            // authentication.getPrincipal() returns the UserDetails object
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();

            // Generate the signed JWT token
            String token = jwtUtil.generateToken(userDetails);

            // Extract role names for the response payload
            List<String> roles = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            LoginResponse loginResponse = new LoginResponse(
                    token,
                    jwtUtil.getJwtExpirationMs() / 1000,  // convert ms → seconds
                    userDetails.getUsername(),
                    roles
            );

            log.info("Login successful for user: '{}' with roles: {}", userDetails.getUsername(), roles);

            return ResponseEntity.ok(ApiResponse.success(
                    "Login successful. Use the accessToken in the Authorization header: 'Bearer <token>'",
                    loginResponse
            ));

        } catch (BadCredentialsException e) {
            log.warn("Login failed for user: '{}' — invalid credentials", loginRequest.getUsername());
            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Invalid username or password."));
        }
    }

    /**
     * GET /api/auth/me — Returns the currently authenticated user's info.
     *
     * This endpoint requires a valid JWT (configured as .authenticated() for all
     * unmatched requests in SecurityConfig).
     *
     * @PreAuthorize — an alternative to URL-based rules, applied at method level.
     * Here we use the injected Authentication directly from Spring Security.
     *
     * @param authentication auto-injected by Spring MVC from the SecurityContext
     * @return 200 with username and roles of the current user
     */
    @GetMapping("/me")
    @Operation(
        summary = "Get current user info",
        description = "Returns the authenticated user's username and roles. Requires a valid JWT."
    )
    public ResponseEntity<ApiResponse<Object>> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body(ApiResponse.error("Not authenticated"));
        }

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        var userInfo = new java.util.HashMap<String, Object>();
        userInfo.put("username", authentication.getName());
        userInfo.put("roles", roles);

        return ResponseEntity.ok(ApiResponse.success("Current user info", userInfo));
    }
}
