package com.example.productmgmt.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * SecurityUsersProperties — Externalised User Credentials Configuration
 *
 * Binds properties prefixed with "app.security" from the active profile's
 * .properties file into a strongly-typed Java object.
 *
 * WHY externalise credentials?
 *   - Separation of concerns: code vs configuration.
 *   - No rebuild required to add/change users.
 *   - Dev credentials stay in application-dev.properties (never deployed to prod).
 *   - Prod credentials come from environment variables injected at runtime by the
 *     platform (Kubernetes Secrets, AWS Secrets Manager, HashiCorp Vault, etc.).
 *
 * @ConfigurationProperties vs @Value:
 *   @Value("${app.security.users[0].password}") works for a single known key.
 *   @ConfigurationProperties binds an ENTIRE subtree — including dynamic lists —
 *   into a POJO. It also provides:
 *     - Type-safety  : wrong types cause startup failures, not silent null values.
 *     - IDE support  : auto-complete in application.properties with the
 *                      spring-boot-configuration-processor on the classpath.
 *     - Validation   : combine with @Validated + JSR-303 annotations.
 *     - Relaxed binding: "first-name", "firstName", "FIRST_NAME" all map to
 *                        the same field.
 *
 * Example properties (application-dev.properties):
 * <pre>
 *   app.security.users[0].username=admin
 *   app.security.users[0].password=admin123
 *   app.security.users[0].roles[0]=ROLE_ADMIN
 *   app.security.users[0].roles[1]=ROLE_USER
 * </pre>
 *
 * @Validated — activates Bean Validation on this properties class at startup.
 *   If any @NotBlank or @NotEmpty constraint fails, the application refuses to
 *   start with a clear error message — no silent misconfigurations.
 */
@ConfigurationProperties(prefix = "app.security")
@Validated
public class SecurityUsersProperties {

    /**
     * List of users to register in the in-memory authentication store.
     * Populated by Spring Boot's relaxed binding from app.security.users[*].
     * @Valid propagates constraint validation to each UserDefinition element.
     */
    @Valid
    private List<UserDefinition> users = new ArrayList<>();

    public List<UserDefinition> getUsers() {
        return users;
    }

    public void setUsers(List<UserDefinition> users) {
        this.users = users;
    }

    // -------------------------------------------------------------------------

    /**
     * UserDefinition — A single user entry read from configuration.
     *
     * Fields:
     *   username : the login name (e.g., "admin").
     *   password : the plaintext password in dev; a BCrypt hash injected via
     *              an environment variable in production.
     *              The service layer (UserDetailsServiceImpl) encodes the value
     *              using BCryptPasswordEncoder at startup.
     *   roles    : list of Spring Security role names (e.g., "ROLE_ADMIN").
     *              Must include the "ROLE_" prefix — Spring Security checks for
     *              "ROLE_ADMIN" when you write hasRole("ADMIN").
     *
     * Why store plaintext password in the properties file (dev only)?
     *   BCrypt hashes are one-way and time-consuming to produce by hand.
     *   Storing a readable password in the non-committed dev file is acceptable
     *   because:
     *     - application-dev.properties should NOT be committed to prod branches.
     *     - Developers need to know the dev password to use the app locally.
     *   In production, ${ENV_VAR} references are used so the plaintext never
     *   appears in any file on the server.
     */
    public static class UserDefinition {

        /**
         * The username used to log in.
         * @NotBlank ensures an empty/whitespace username causes startup failure.
         */
        @NotBlank(message = "app.security.users[*].username must not be blank")
        private String username;

        /**
         * The password for this user.
         * Dev  : plaintext (e.g., "admin123") — encoded by BCrypt at startup.
         * Prod : injected via environment variable (e.g., ${ADMIN_PASSWORD}).
         * @NotBlank ensures a missing password causes startup failure rather than
         * silently allowing empty-password logins.
         */
        @NotBlank(message = "app.security.users[*].password must not be blank")
        private String password;

        /**
         * Spring Security authority names for this user.
         * Convention: use "ROLE_" prefix (e.g., "ROLE_ADMIN", "ROLE_USER").
         * @NotEmpty ensures at least one role is assigned.
         */
        @NotEmpty(message = "app.security.users[*].roles must not be empty")
        private List<String> roles = new ArrayList<>();

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }

        @Override
        public String toString() {
            // Intentionally omitting password from toString() to prevent accidental logging
            return "UserDefinition{username='" + username + "', roles=" + roles + "}";
        }
    }
}
