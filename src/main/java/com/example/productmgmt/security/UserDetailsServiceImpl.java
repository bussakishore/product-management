package com.example.productmgmt.security;

import com.example.productmgmt.config.SecurityUsersProperties;
import com.example.productmgmt.config.SecurityUsersProperties.UserDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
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
import java.util.stream.Collectors;

/**
 * UserDetailsServiceImpl — Custom UserDetailsService backed by externalised config
 *
 * Spring Security requires a UserDetailsService bean to load user information
 * during authentication. When a login attempt is made, Spring Security calls
 * loadUserByUsername(username) and then verifies the provided password against
 * the stored (encoded) password using a PasswordEncoder.
 *
 * Users are no longer hardcoded here. They are read from configuration files:
 *   Development : application-dev.properties   (plaintext passwords, never go to prod)
 *   Production  : application-prod.properties  (passwords injected via env vars)
 *
 * This pattern follows the 12-Factor App methodology (Factor III — Config):
 *   "Store config in the environment" — separating code from credentials so the
 *   same codebase runs in dev, staging, and prod without changes.
 *
 * UserDetails interface (Spring Security contract):
 *   getUsername()    : the login name
 *   getPassword()    : BCrypt-encoded password hash
 *   getAuthorities() : collection of GrantedAuthority (roles/permissions)
 *
 * @Service — registers as a Spring bean; auto-detected by SecurityConfig
 *   which declares AuthenticationManager using this bean.
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    /**
     * Stores BCrypt-encoded passwords separately from UserDetails objects.
     *
     * WHY NOT store UserDetails directly?
     * Spring Security calls eraseCredentials() on UserDetails after each
     * authentication attempt. This sets the password field to null on the
     * SAME object reference stored in the map, causing all subsequent login
     * attempts to see an "Empty encoded password" and fail.
     * Storing only the encoded password string (immutable) and building a fresh
     * UserDetails on each loadUserByUsername() call avoids this entirely.
     */
    private final Map<String, String> encodedPasswords = new HashMap<>();
    private final Map<String, List<GrantedAuthority>> userAuthorities = new HashMap<>();

    /**
     * Builds the in-memory credential store from the externalised configuration.
     *
     * Configuration flow:
     *   application-dev.properties  →  SecurityUsersProperties  →  here
     *
     * Each UserDefinition from the config contains a plaintext password (dev) or
     * an env-var-injected value (prod). We encode it once with BCrypt at startup
     * and store only the resulting hash — the original plaintext is never retained.
     *
     * BCrypt encoding is done here (not in the properties class) because:
     *   1. Properties classes should be pure data holders.
     *   2. Encoding needs a PasswordEncoder bean — injecting that into a
     *      @ConfigurationProperties class would add unnecessary coupling.
     *
     * @param securityUsersProperties user definitions loaded from config files
     * @param passwordEncoder BCryptPasswordEncoder from PasswordEncoderConfig
     */
    public UserDetailsServiceImpl(SecurityUsersProperties securityUsersProperties,
                                   PasswordEncoder passwordEncoder) {
        List<UserDefinition> users = securityUsersProperties.getUsers();

        if (users.isEmpty()) {
            log.warn("No users defined in app.security.users — authentication will fail for all requests!");
        }

        for (UserDefinition userDef : users) {
            String username = userDef.getUsername().toLowerCase();

            // Encode the password from config using BCrypt.
            // The plaintext is only held in memory for the duration of this line.
            encodedPasswords.put(username, passwordEncoder.encode(userDef.getPassword()));

            // Convert String role names ("ROLE_ADMIN") → GrantedAuthority objects
            List<GrantedAuthority> authorities = userDef.getRoles().stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());
            userAuthorities.put(username, authorities);

            log.info("Registered user '{}' with roles: {}", username, userDef.getRoles());
        }

        log.info("In-memory user store initialised with {} user(s) from configuration", encodedPasswords.size());
    }

    /**
     * Creates a FRESH UserDetails object on every call.
     *
     * This is critical: returning the same cached object would allow Spring
     * Security's credential erasure to null out the stored password after the
     * first authentication, breaking all future logins.
     * Building a new User each time uses the immutable encodedPassword string
     * from our map, which is never affected by eraseCredentials().
     *
     * Called by Spring Security's DaoAuthenticationProvider during the login flow:
     *   1. Client sends username + password to POST /api/auth/login.
     *   2. AuthController calls AuthenticationManager.authenticate().
     *   3. DaoAuthenticationProvider calls loadUserByUsername(username).
     *   4. DaoAuthenticationProvider compares passwords using PasswordEncoder.matches().
     *   5. If match → Authentication is populated and returned.
     *   6. If no match → BadCredentialsException is thrown.
     *
     * @param username the username from the login request or JWT subject claim
     * @return a freshly constructed UserDetails for this user
     * @throws UsernameNotFoundException if no user exists with this username
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String lowerUsername = username.toLowerCase();
        String encodedPassword = encodedPasswords.get(lowerUsername);

        if (encodedPassword == null) {
            log.warn("Authentication attempt for unknown user: '{}'", username);
            throw new UsernameNotFoundException("User not found: " + username);
        }

        List<GrantedAuthority> authorities = userAuthorities.get(lowerUsername);
        log.debug("Loaded user '{}' with roles: {}", lowerUsername,
                authorities.stream().map(GrantedAuthority::getAuthority).toList());

        // Build a fresh UserDetails — never reuse the same object across calls
        return User.withUsername(lowerUsername)
                .password(encodedPassword)
                .authorities(authorities)
                .build();
    }

    /**
     * Returns all registered usernames.
     * Useful for admin endpoints or health checks.
     * Intentionally returns only usernames — never passwords.
     *
     * @return unmodifiable list of registered usernames
     */
    public List<String> getAllUsernames() {
        return List.copyOf(encodedPasswords.keySet());
    }
}
