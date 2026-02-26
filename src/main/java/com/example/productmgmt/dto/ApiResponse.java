package com.example.productmgmt.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * ApiResponse<T> — Generic API Response Wrapper
 *
 * Wraps every API response in a consistent envelope so clients always
 * see the same top-level structure (success, message, data, timestamp).
 *
 * @JsonInclude(NON_NULL) — Jackson omits null fields from JSON output,
 * keeping error responses clean (no "data": null).
 *
 * Static factory methods (success / error) provide a fluent API for
 * building standard responses without verbose constructor calls.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    // ---- No-arg constructor ----
    public ApiResponse() {
        this.timestamp = LocalDateTime.now();
    }

    // ---- All-args constructor ----
    public ApiResponse(boolean success, String message, T data, LocalDateTime timestamp) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
    }

    // ---- Getters ----
    public boolean isSuccess()          { return success; }
    public String getMessage()          { return message; }
    public T getData()                  { return data; }
    public LocalDateTime getTimestamp() { return timestamp; }

    // ---- Setters ----
    public void setSuccess(boolean success)          { this.success = success; }
    public void setMessage(String message)           { this.message = message; }
    public void setData(T data)                      { this.data = data; }
    public void setTimestamp(LocalDateTime timestamp){ this.timestamp = timestamp; }

    // ---- Static factory methods ----

    /** Success response with a data payload. */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, LocalDateTime.now());
    }

    /** Success response without a data payload (e.g., DELETE). */
    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(true, message, null, LocalDateTime.now());
    }

    /** Error response. */
    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, LocalDateTime.now());
    }

    // ---- Builder ----
    public static <T> Builder<T> builder() { return new Builder<>(); }

    public static final class Builder<T> {
        private boolean success;
        private String message;
        private T data;
        private LocalDateTime timestamp = LocalDateTime.now();

        public Builder<T> success(boolean success)          { this.success = success; return this; }
        public Builder<T> message(String message)           { this.message = message; return this; }
        public Builder<T> data(T data)                      { this.data = data; return this; }
        public Builder<T> timestamp(LocalDateTime timestamp){ this.timestamp = timestamp; return this; }

        public ApiResponse<T> build() {
            return new ApiResponse<>(success, message, data, timestamp);
        }
    }
}
