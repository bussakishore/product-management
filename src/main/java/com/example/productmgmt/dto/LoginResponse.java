package com.example.productmgmt.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * LoginResponse — Authentication Success Response DTO
 *
 * Returned by POST /api/auth/login on successful authentication.
 * The client stores the accessToken and sends it with every subsequent
 * request in the Authorization header:
 *
 *   Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
 *
 * Token format: JWT (JSON Web Token), Base64URL-encoded, signed with HMAC-SHA256.
 * Structure:  header.payload.signature
 *
 * tokenType: Always "Bearer" — part of the OAuth 2.0 Bearer Token standard (RFC 6750).
 * expiresIn: Seconds until the token expires (client should refresh before this).
 * roles:     The authenticated user's roles, so clients can adjust UI accordingly.
 */
@Schema(description = "JWT authentication response")
public class LoginResponse {

    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String accessToken;

    @Schema(description = "Token type", example = "Bearer")
    private String tokenType = "Bearer";

    @Schema(description = "Token validity in seconds", example = "86400")
    private long expiresIn;

    @Schema(description = "Authenticated username", example = "admin")
    private String username;

    @Schema(description = "User roles", example = "[\"ROLE_ADMIN\"]")
    private List<String> roles;

    public LoginResponse() {}

    public LoginResponse(String accessToken, long expiresIn, String username, List<String> roles) {
        this.accessToken = accessToken;
        this.expiresIn   = expiresIn;
        this.username    = username;
        this.roles       = roles;
    }

    public String getAccessToken()  { return accessToken; }
    public String getTokenType()    { return tokenType; }
    public long   getExpiresIn()    { return expiresIn; }
    public String getUsername()     { return username; }
    public List<String> getRoles()  { return roles; }

    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public void setTokenType(String tokenType)     { this.tokenType = tokenType; }
    public void setExpiresIn(long expiresIn)       { this.expiresIn = expiresIn; }
    public void setUsername(String username)       { this.username = username; }
    public void setRoles(List<String> roles)       { this.roles = roles; }
}
