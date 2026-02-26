package com.example.productmgmt.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * WebConfig — Spring MVC Web Configuration
 *
 * NOTE: CORS configuration has been moved to SecurityConfig.corsConfigurationSource().
 *
 * When Spring Security is on the classpath, CORS must be configured at the
 * Security filter level — Security filters run before MVC filters, so
 * preflight OPTIONS requests would be rejected by Spring Security before ever
 * reaching this WebMvcConfigurer. SecurityConfig.corsConfigurationSource() is
 * the single authoritative source of CORS rules.
 *
 * This class is retained for any future MVC customizations such as:
 *   - addInterceptors()     : request interceptors (e.g., logging, rate limiting)
 *   - addViewControllers()  : simple view mappings
 *   - addResourceHandlers() : static resource serving customization
 *   - configureMessageConverters() : custom Jackson/XML message converters
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    // CORS is handled by SecurityConfig.corsConfigurationSource()
    // Add further MVC customizations here as needed.
}
