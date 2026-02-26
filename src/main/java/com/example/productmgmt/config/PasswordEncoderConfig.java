package com.example.productmgmt.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * PasswordEncoderConfig — Isolated PasswordEncoder Bean
 *
 * Why is this a separate class?
 *
 * Circular dependency problem (avoided by this class):
 *   SecurityConfig → JwtAuthenticationFilter → UserDetailsServiceImpl → PasswordEncoder
 *   If PasswordEncoder were a @Bean inside SecurityConfig, Spring would try to
 *   create SecurityConfig first (to get PasswordEncoder) — but SecurityConfig
 *   already depends on JwtAuthenticationFilter which depends on UserDetailsServiceImpl
 *   which in turn needs PasswordEncoder from SecurityConfig. Deadlock.
 *
 * Solution: Move PasswordEncoder to its own @Configuration class that has NO
 * dependencies on the security beans. Spring can create this first, then inject
 * it into UserDetailsServiceImpl, breaking the circular chain.
 *
 * BCryptPasswordEncoder:
 *   - Uses the bcrypt adaptive hashing algorithm (designed for password hashing).
 *   - Automatically generates and embeds a unique salt per password.
 *   - Default strength (cost factor) = 10 → ~100ms per hash on modern hardware.
 *   - Hash format: $2a$10$<22-char salt><31-char hash>
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * Creates the application-wide PasswordEncoder bean.
     * Singleton scope — one instance shared by UserDetailsServiceImpl and
     * DaoAuthenticationProvider.
     *
     * @return BCryptPasswordEncoder with default cost factor (10)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
