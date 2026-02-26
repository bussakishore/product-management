package com.example.productmgmt.config;

import com.example.productmgmt.security.JwtAuthenticationFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * SecurityConfig — Spring Security Configuration
 *
 * This is the central security configuration class. It replaces the old
 * WebSecurityConfigurerAdapter (deprecated in Spring Security 5.7+) with a
 * component-based SecurityFilterChain bean approach.
 *
 * @Configuration   : Source of @Bean definitions.
 * @EnableWebSecurity: Enables Spring Security's web security support and
 *   provides the Spring MVC integration. Activates the security filter chain.
 * @EnableMethodSecurity: Activates method-level security annotations:
 *   @PreAuthorize("hasRole('ADMIN')")  — checked BEFORE method execution
 *   @PostAuthorize("returnObject.owner == authentication.name") — after
 *   @Secured("ROLE_ADMIN")            — simpler role check
 *   prePostEnabled=true (default in @EnableMethodSecurity)
 *
 * Key security concepts implemented here:
 *   1. JWT-based stateless authentication (no HTTP sessions).
 *   2. CORS configured at the Security layer (overrides WebMvcConfigurer CORS).
 *   3. CSRF disabled (safe for stateless REST APIs using JWT).
 *   4. Role-based URL authorization rules.
 *   5. BCrypt password encoding.
 *   6. Custom JWT filter inserted before the default authentication filter.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          UserDetailsService userDetailsService,
                          PasswordEncoder passwordEncoder) {
        this.jwtAuthFilter    = jwtAuthFilter;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder  = passwordEncoder;
    }

    /**
     * SecurityFilterChain — The core security configuration bean.
     *
     * This replaces the old configure(HttpSecurity http) override pattern.
     * HttpSecurity is a builder that configures how HTTP requests are secured.
     *
     * Configuration breakdown:
     *
     * 1. cors(cors -> cors.configurationSource(corsConfigurationSource()))
     *    Plugs in our CorsConfigurationSource bean (defined below).
     *    IMPORTANT: When Spring Security is active, CORS must be configured HERE,
     *    not just in WebMvcConfigurer — Security filters run before MVC and would
     *    reject preflight OPTIONS requests before they reach WebConfig.
     *
     * 2. csrf(csrf -> csrf.disable())
     *    CSRF protection is relevant for cookie/session-based auth (not JWT).
     *    With JWT in the Authorization header, CSRF attacks are not possible
     *    because malicious sites can't read/inject the Authorization header.
     *    Also required to allow H2 console (which uses iframe and form POST).
     *
     * 3. sessionManagement(STATELESS)
     *    Tells Spring Security to never create or use HTTP sessions.
     *    Each request must carry its own JWT — no server-side session state.
     *
     * 4. authorizeHttpRequests(...)
     *    URL-based authorization rules (evaluated in order, first match wins):
     *      - Public endpoints: login, Swagger UI, OpenAPI docs, H2 console, static files
     *      - GET /products: readable by authenticated users of any role
     *      - POST /products: requires ADMIN or USER role
     *      - PUT/DELETE: requires ADMIN role only
     *      - Everything else: must be authenticated
     *
     * 5. addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
     *    Inserts our JWT filter BEFORE Spring's default username/password filter.
     *    This ensures the SecurityContext is populated with JWT auth info before
     *    Spring Security checks authorization.
     *
     * 6. headers(h -> h.frameOptions(fo -> fo.sameOrigin()))
     *    Allows the H2 console to load in an iframe from the same origin.
     *    Without this, X-Frame-Options: DENY blocks the H2 console UI.
     *
     * @param http the HttpSecurity builder
     * @return the built SecurityFilterChain
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.info("Configuring Spring Security filter chain");

        http
            // ---- CORS: delegate to our CorsConfigurationSource bean ----
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ---- CSRF: disabled for stateless JWT REST API ----
            .csrf(csrf -> csrf.disable())

            // ---- Sessions: never create, never use ----
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // ---- URL-based Authorization Rules ----
            .authorizeHttpRequests(auth -> auth

                // ---- Fully Public endpoints (no token required) ----
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html",
                                 "/v3/api-docs/**", "/swagger-resources/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/", "/index.html", "/favicon.ico",
                                 "/*.css", "/*.js", "/*.png").permitAll()

                // ---- Product READ: any authenticated user ----
                .requestMatchers(HttpMethod.GET, "/api/v1/products/**").authenticated()

                // ---- Product CREATE: ADMIN or USER role ----
                .requestMatchers(HttpMethod.POST, "/api/v1/products/**")
                    .hasAnyRole("ADMIN", "USER")

                // ---- Product UPDATE / DELETE: ADMIN only ----
                .requestMatchers(HttpMethod.PUT, "/api/v1/products/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/products/**").hasRole("ADMIN")

                // ---- Actuator (beyond health/info): ADMIN only ----
                .requestMatchers("/actuator/**").hasRole("ADMIN")

                // ---- Everything else requires authentication ----
                .anyRequest().authenticated()
            )

            // ---- Frame options: allow H2 console iframe from same origin ----
            .headers(headers ->
                headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))

            // ---- Insert JWT filter before the default auth filter ----
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * CorsConfigurationSource — CORS rules applied at the Security layer.
     *
     * When Spring Security is on the classpath, CORS preflight (OPTIONS) requests
     * must be handled by Security before reaching the MVC layer. This bean provides
     * the authoritative CORS configuration.
     *
     * Why override WebConfig?
     *   Security filters run first. Without this, Spring Security rejects OPTIONS
     *   requests with 403 Forbidden, preventing the actual request from ever being made.
     *
     * allowedOriginPatterns("*") — allows all origins (use specific domains in prod).
     * allowCredentials(true) — needed for cookies/Authorization headers.
     *   NOTE: allowCredentials(true) REQUIRES allowedOriginPatterns (not allowedOrigins("*")).
     * maxAge(3600) — browser caches preflight for 1 hour (reduces OPTIONS requests).
     *
     * @return configured CorsConfigurationSource
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Allow all origins in dev — in production, restrict to your frontend domain:
        // config.setAllowedOrigins(List.of("https://yourfrontend.com"));
        config.setAllowedOriginPatterns(List.of("*"));

        // All standard HTTP methods including OPTIONS for preflight
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));

        // Standard and custom headers the client is allowed to send
        config.setAllowedHeaders(List.of(
                "Authorization",        // JWT bearer token
                "Content-Type",         // application/json
                "Accept",
                "Origin",
                "X-Requested-With",
                "Cache-Control"
        ));

        // Headers the browser is allowed to read from the response
        config.setExposedHeaders(List.of("Authorization", "Content-Disposition"));

        // Allow cookies and the Authorization header to be sent cross-origin
        config.setAllowCredentials(true);

        // Cache preflight response for 1 hour — reduces OPTIONS requests
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);  // applies to ALL paths
        return source;
    }

    /**
     * DaoAuthenticationProvider — connects UserDetailsService + PasswordEncoder.
     * PasswordEncoder bean is defined in PasswordEncoderConfig to avoid a circular
     * dependency (SecurityConfig → JwtFilter → UserDetailsServiceImpl → PasswordEncoder).
     * Spring injects PasswordEncoder here from PasswordEncoderConfig.
     *
     * Spring Security uses this provider during the authentication process:
     *   1. Load UserDetails by username (via UserDetailsService).
     *   2. Compare the submitted password with the stored hash (via PasswordEncoder).
     *   3. Return an authenticated Authentication object if passwords match.
     *
     * @return configured DaoAuthenticationProvider
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);  // injected from PasswordEncoderConfig
        return provider;
    }

    /**
     * AuthenticationManager — the central authentication orchestrator.
     *
     * AuthController calls authenticationManager.authenticate(credentials) to
     * trigger the full authentication flow (load user → check password → return auth).
     *
     * AuthenticationConfiguration.getAuthenticationManager() returns the
     * auto-configured manager that uses our DaoAuthenticationProvider bean.
     *
     * @param authConfig provided by Spring Security auto-configuration
     * @return the configured AuthenticationManager
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
