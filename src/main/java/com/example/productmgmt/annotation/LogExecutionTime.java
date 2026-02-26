package com.example.productmgmt.annotation;

import java.lang.annotation.*;

/**
 * LogExecutionTime — Custom Marker Annotation
 *
 * This is a custom annotation used as a pointcut target for AOP advice.
 * Annotate any method with @LogExecutionTime and the AOP aspect (LoggingAspect)
 * will automatically measure and log how long that method takes to execute.
 *
 * Why create a custom annotation instead of using existing pointcut expressions?
 *   1. Opt-in: Only methods explicitly annotated are intercepted, not all methods
 *      in a package. This is more surgical than wildcarded pointcut expressions.
 *   2. Self-documenting: @LogExecutionTime on a method clearly states intent.
 *   3. Portable: The annotation can be placed on methods in ANY package;
 *      no need to update pointcut expressions when code is reorganized.
 *
 * Java Annotation Meta-Annotations explained:
 *
 * @Target(ElementType.METHOD) — Restricts usage to method declarations only.
 *   ElementType.TYPE would allow class-level annotation.
 *   ElementType.FIELD would allow field annotation.
 *   Attempting to use @LogExecutionTime on a class or field will fail at compile time.
 *
 * @Retention(RetentionPolicy.RUNTIME) — The annotation is retained in the
 *   compiled bytecode AND accessible via reflection at runtime.
 *   RUNTIME is required for Spring AOP, which uses reflection to check annotations.
 *   RetentionPolicy.SOURCE  → discarded after compilation (like @SuppressWarnings).
 *   RetentionPolicy.CLASS   → kept in bytecode, but NOT visible via reflection.
 *   RetentionPolicy.RUNTIME → kept in bytecode AND visible via reflection (needed here).
 *
 * @Documented — Includes this annotation in Javadoc generated for annotated elements.
 *   Without this, the annotation appears in the source but not in generated docs.
 *
 * @Inherited — Allows subclasses to inherit this annotation from their superclass.
 *   (Only applicable for class-level annotations; included here for completeness.)
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogExecutionTime {

    /**
     * Optional description for what operation is being timed.
     * Appears in log output when provided.
     * Default is an empty string (logged as the method name).
     *
     * Example usage:
     *   @LogExecutionTime(description = "Expensive database query")
     *   public List<Product> findAll() { ... }
     */
    String description() default "";
}
