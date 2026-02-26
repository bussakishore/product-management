package com.example.productmgmt.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * ErrorResponse — Structured Error Payload
 *
 * Returned by GlobalExceptionHandler for all error scenarios.
 * @JsonInclude(NON_NULL) prevents null fields (like validationErrors)
 * from appearing in responses where they are not applicable.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private int status;
    private String error;
    private String message;
    private String path;
    private LocalDateTime timestamp;
    private Map<String, String> validationErrors;
    private List<String> errors;

    public ErrorResponse() {
        this.timestamp = LocalDateTime.now();
    }

    public ErrorResponse(int status, String error, String message, String path,
                         LocalDateTime timestamp, Map<String, String> validationErrors, List<String> errors) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.validationErrors = validationErrors;
        this.errors = errors;
    }

    // ---- Getters ----
    public int getStatus()                              { return status; }
    public String getError()                            { return error; }
    public String getMessage()                          { return message; }
    public String getPath()                             { return path; }
    public LocalDateTime getTimestamp()                 { return timestamp; }
    public Map<String, String> getValidationErrors()    { return validationErrors; }
    public List<String> getErrors()                     { return errors; }

    // ---- Setters ----
    public void setStatus(int status)                                   { this.status = status; }
    public void setError(String error)                                  { this.error = error; }
    public void setMessage(String message)                              { this.message = message; }
    public void setPath(String path)                                    { this.path = path; }
    public void setTimestamp(LocalDateTime timestamp)                   { this.timestamp = timestamp; }
    public void setValidationErrors(Map<String, String> validationErrors){ this.validationErrors = validationErrors; }
    public void setErrors(List<String> errors)                          { this.errors = errors; }

    // ---- Builder ----
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private int status;
        private String error;
        private String message;
        private String path;
        private LocalDateTime timestamp = LocalDateTime.now();
        private Map<String, String> validationErrors;
        private List<String> errors;

        public Builder status(int status)                                    { this.status = status; return this; }
        public Builder error(String error)                                   { this.error = error; return this; }
        public Builder message(String message)                               { this.message = message; return this; }
        public Builder path(String path)                                     { this.path = path; return this; }
        public Builder timestamp(LocalDateTime timestamp)                    { this.timestamp = timestamp; return this; }
        public Builder validationErrors(Map<String, String> validationErrors){ this.validationErrors = validationErrors; return this; }
        public Builder errors(List<String> errors)                           { this.errors = errors; return this; }

        public ErrorResponse build() {
            return new ErrorResponse(status, error, message, path, timestamp, validationErrors, errors);
        }
    }
}
