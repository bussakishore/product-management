package com.example.productmgmt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * ProductManagementApplication — Entry Point
 *
 * This is the bootstrap class for the entire Spring Boot application.
 *
 * Key annotations explained:
 *
 * @SpringBootApplication is a convenience meta-annotation that combines:
 *   - @Configuration      : Marks this class as a source of bean definitions.
 *   - @EnableAutoConfiguration : Tells Spring Boot to automatically configure
 *                               beans based on the jars present on the classpath
 *                               (e.g., DataSource for H2, DispatcherServlet for Web).
 *   - @ComponentScan      : Scans this package and sub-packages for Spring
 *                           components (@Component, @Service, @Repository,
 *                           @Controller, @RestController, @Aspect, etc.).
 *
 * @EnableCaching activates Spring's annotation-driven cache management.
 *   Without this, @Cacheable / @CacheEvict / @CachePut on service methods
 *   are silently ignored. By default, Spring uses ConcurrentMapCacheManager
 *   (in-memory, no extra infrastructure needed).
 */
@SpringBootApplication
@EnableCaching
public class ProductManagementApplication {

    /**
     * main() — JVM entry point.
     *
     * SpringApplication.run() performs the following:
     *   1. Creates an ApplicationContext (Spring IoC container).
     *   2. Registers all @Component-annotated beans.
     *   3. Applies auto-configuration (embedded Tomcat, H2, JPA, etc.).
     *   4. Starts the embedded web server (default port 8080).
     *   5. Publishes ApplicationStartedEvent, ApplicationReadyEvent, etc.
     *
     * @param args command-line arguments (e.g., --spring.profiles.active=prod)
     */
    public static void main(String[] args) {
        SpringApplication.run(ProductManagementApplication.class, args);
    }
}
