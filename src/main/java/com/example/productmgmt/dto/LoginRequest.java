package com.example.productmgmt.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * LoginRequest — Authentication Request DTO
 *
 * Carries the credentials the client submits to POST /api/auth/login.
 * Bean Validation ensures neither field is blank before the controller
 * even reaches the AuthenticationManager.
 *
 * Why a dedicated DTO instead of Spring Security's default form login?
 *   - REST APIs use JSON bodies, not form-encoded POST data.
 *   - Gives us full control over the login response structure.
 *   - Allows adding fields later (e.g., MFA code, device fingerprint).
 */
@Schema(description = "Login credentials")
public class LoginRequest {

    @NotBlank(message = "Username must not be blank")
    @Schema(description = "Username", example = "admin")
    private String username;

    @NotBlank(message = "Password must not be blank")
    @Schema(description = "Password", example = "admin123")
    private String password;

    public LoginRequest() {}

    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
}
