package com.example.productmgmt.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * UserDetailsServiceImpl — Custom UserDetailsService
 *
 * Spring Security requires a UserDetailsService bean to load user information
 * during authentication. When a login attempt is made, Spring Security calls
 * loadUserByUsername(username) and then verifies the provided password against
 * the stored (encoded) password using a PasswordEncoder.
 *
 * This implementation uses an in-memory Map for simplicity (no extra DB table needed).
 * In production, replace this with a JPA-backed UserRepository lookup.
 *
 * User model:
 *   - admin / admin123  → ROLE_ADMIN (full access: create, update, delete, read)
 *   - user  / user123   → ROLE_USER  (read-only access: GET endpoints only)
 *   - viewer / viewer123 → ROLE_VIEWER (also read-only, for demonstrating multiple roles)
 *
 * UserDetails interface (Spring Security contract):
 *   getUsername()     : the login name
 *   getPassword()     : BCrypt-encoded password hash
 *   getAuthorities()  : collection of GrantedAuthority (roles/permissions)
 *   isAccountNonExpired/Locked/CredentialsNonExpired/Enabled : account status flags
 *
 * Spring Security's User (org.springframework.security.core.userdetails.User)
 * implements UserDetails with a convenient static factory: User.withUsername(...).
 *
 * @Service — registers as a Spring bean; auto-detected by SecurityConfig
 *   which declares AuthenticationManager using this bean.
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    /**
     * In-memory user store.
     * Key: username (lowercase)
     * Value: UserDetails with encoded password and roles
     *
     * The PasswordEncoder is injected here to encode passwords at startup.
     * We use BCryptPasswordEncoder (configured in SecurityConfig) — BCrypt
     * automatically adds a random salt, making each hash unique even for the
     * same plaintext password.
     *
     * Why not store plaintext? Rainbow table attacks and database dumps would
     * immediately expose all passwords. BCrypt's cost factor (default 10)
     * makes brute-force computationally expensive.
     */
    private final Map<String, UserDetails> users = new HashMap<>();

    /**
     * Builds the in-memory user store at bean construction time.
     * PasswordEncoder is injected to encode plaintext passwords into BCrypt hashes.
     *
     * @param passwordEncoder the BCryptPasswordEncoder bean from SecurityConfig
     */
    public UserDetailsServiceImpl(PasswordEncoder passwordEncoder) {
        // ADMIN — full CRUD access
        users.put("admin", User.withUsername("admin")
                .password(passwordEncoder.encode("admin123"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN"),
                        new SimpleGrantedAuthority("ROLE_USER")
                )
                .build());

        // USER — can read and create, but not delete or update
        users.put("user", User.withUsername("user")
                .password(passwordEncoder.encode("user123"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_USER")
                )
                .build());

        // VIEWER — read-only
        users.put("viewer", User.withUsername("viewer")
                .password(passwordEncoder.encode("viewer123"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_VIEWER")
                )
                .build());

        log.info("In-memory user store initialized with {} users", users.size());
    }

    /**
     * Loads a UserDetails object by username.
     *
     * Called by Spring Security's DaoAuthenticationProvider during the login flow:
     *   1. Client sends username + password to POST /api/auth/login.
     *   2. AuthController calls AuthenticationManager.authenticate().
     *   3. DaoAuthenticationProvider calls loadUserByUsername(username).
     *   4. DaoAuthenticationProvider compares passwords using PasswordEncoder.matches().
     *   5. If match → Authentication is populated and returned.
     *   6. If no match → BadCredentialsException is thrown.
     *
     * Also called by JwtAuthenticationFilter on every request to reload UserDetails
     * (in case roles changed since the token was issued — in-memory won't change,
     * but a DB-backed implementation would reflect real-time changes).
     *
     * @param username the username from the login request or JWT subject claim
     * @return the UserDetails for this user
     * @throws UsernameNotFoundException if no user exists with this username
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserDetails user = users.get(username.toLowerCase());
        if (user == null) {
            log.warn("User not found: '{}'", username);
            throw new UsernameNotFoundException("User not found: " + username);
        }
        log.debug("Loaded user: '{}' with roles: {}", username,
                user.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .toList());
        return user;
    }

    /**
     * Returns all usernames in the store.
     * Used for display/debug — not part of the UserDetailsService contract.
     *
     * @return list of registered usernames
     */
    public List<String> getAllUsernames() {
        return List.copyOf(users.keySet());
    }
}
