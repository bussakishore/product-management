package com.example.productmgmt.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Clock;
import java.time.ZoneId;

/**
 * AppConfig — Application-Level Configuration
 *
 * @Configuration marks this class as a source of bean definitions.
 * Spring processes @Bean methods inside @Configuration classes and registers
 * their return values as singleton beans in the ApplicationContext.
 *
 * Difference between @Configuration and @Component:
 *   @Configuration: Spring creates a CGLIB subclass (proxy) of this class to
 *     intercept @Bean method calls, ensuring singleton semantics. If methodA()
 *     calls methodB() (both @Bean), Spring returns the cached singleton instead
 *     of creating a new instance. This is called "full" configuration mode.
 *   @Component: @Bean methods work without the CGLIB proxy — calling another
 *     @Bean method creates a new instance each time ("lite" configuration mode).
 *
 * @EnableConfigurationProperties: Activates @ConfigurationProperties beans
 * (used for type-safe binding of application.properties to POJOs).
 *
 * @Slf4j: Generates the Logger field automatically.
 */
@Configuration
@EnableConfigurationProperties({AppConfig.AppProperties.class, SecurityUsersProperties.class})
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    /**
     * @Value — Injects a single property value from application.properties.
     * Supports Spring Expression Language (SpEL): @Value("#{T(Math).PI}")
     * Supports default values: @Value("${property:defaultValue}")
     *
     * "${app.name:Product Management API}" means:
     *   - Inject the value of 'app.name' from application.properties.
     *   - If the property is not defined, use "Product Management API" as default.
     */
    @Value("${app.name:Product Management API}")
    private String appName;

    @Value("${app.version:1.0.0}")
    private String appVersion;

    /**
     * @Bean — Declares this method's return value as a Spring bean.
     * The bean name defaults to the method name: "applicationClock".
     *
     * Clock is a Java time utility providing the current time.
     * Making it a bean allows tests to inject a fixed/mocked Clock instead of
     * the system clock, making time-dependent tests deterministic.
     *
     * @Profile("!test") — This bean is active in all profiles EXCEPT "test".
     * In test profile, tests can provide their own Clock mock.
     *
     * @return UTC system clock bean
     */
    @Bean
    @Profile("!test")
    public Clock applicationClock() {
        log.info("Initializing application clock (UTC)");
        return Clock.system(ZoneId.of("UTC"));
    }

    /**
     * @Bean without @Profile — available in all profiles.
     * This is a simple named bean providing the application name string,
     * demonstrating @Value injection and @Bean together.
     *
     * @return the application display name
     */
    @Bean(name = "applicationName")
    public String applicationName() {
        log.info("Application: {} v{}", appName, appVersion);
        return appName + " v" + appVersion;
    }

    // ================================================================
    // @ConfigurationProperties — Type-Safe Property Binding
    // ================================================================

    /**
     * AppProperties — Type-Safe Configuration Properties POJO
     *
     * @ConfigurationProperties(prefix = "app") binds all properties starting
     * with "app." from application.properties to the fields of this class:
     *   app.name        → name
     *   app.version     → version
     *   app.description → description
     *   app.max-page-size → maxPageSize (kebab-case auto-converted to camelCase)
     *
     * Advantages over @Value:
     *   1. Type-safe: wrong types cause startup failures, not runtime NPEs.
     *   2. Group related properties in a single object.
     *   3. IDE auto-completion support when spring-boot-configuration-processor is added.
     *   4. Supports nested objects, lists, and maps.
     *   5. Validated with JSR-303 (@NotNull, @Min, @Max).
     *
     * This is a Java record (Java 16+) — immutable by design.
     * Records automatically generate constructor, getters, equals, hashCode, toString.
     * Works with @ConfigurationProperties since Spring Boot 2.6+ via constructor binding.
     */
    @ConfigurationProperties(prefix = "app")
    public record AppProperties(
            String name,
            String version,
            String description,
            int maxPageSize
    ) {
        /**
         * Compact canonical constructor — normalizes configuration at startup.
         * If maxPageSize is not positive (e.g., not set), defaults to 100.
         * Records in Java enforce immutability; we reassign the canonical parameter
         * before the record fields are finalized.
         */
        public AppProperties {
            if (maxPageSize <= 0) {
                maxPageSize = 100;
            }
            if (name == null) {
                name = "Product Management API";
            }
            if (version == null) {
                version = "1.0.0";
            }
        }
    }
}
