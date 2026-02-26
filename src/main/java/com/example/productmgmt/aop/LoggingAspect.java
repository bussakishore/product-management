package com.example.productmgmt.aop;

import com.example.productmgmt.annotation.LogExecutionTime;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * LoggingAspect — AOP Aspect for cross-cutting logging concerns.
 *
 * Demonstrates all five AOP advice types:
 *   @Before        — runs before the matched method.
 *   @After         — runs after (always, like finally).
 *   @AfterReturning— runs only on successful return.
 *   @AfterThrowing — runs only when an exception is thrown.
 *   @Around        — wraps the method; controls whether it runs.
 *
 * @Pointcut defines reusable named pointcut expressions:
 *   serviceLayerMethods()     — all methods in the service package.
 *   controllerLayerMethods()  — all methods in the controller package.
 *   logExecutionTimeAnnotated()— methods annotated with @LogExecutionTime.
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    // ================================================================
    // POINTCUT DEFINITIONS
    // ================================================================

    /**
     * Matches all methods in com.example.productmgmt.service and sub-packages.
     * The trailing ".." means "this package and all sub-packages".
     */
    @Pointcut("execution(* com.example.productmgmt.service..*(..))")
    public void serviceLayerMethods() {}

    /** Matches all methods in the controller package. */
    @Pointcut("execution(* com.example.productmgmt.controller..*(..))")
    public void controllerLayerMethods() {}

    /**
     * Matches methods annotated with @LogExecutionTime.
     * More surgical than package-wide pointcuts — only explicitly annotated methods.
     */
    @Pointcut("@annotation(com.example.productmgmt.annotation.LogExecutionTime)")
    public void logExecutionTimeAnnotated() {}

    // ================================================================
    // ADVICE METHODS
    // ================================================================

    /**
     * @Before — executes BEFORE the service method runs.
     * Logs the class, method name, and arguments for audit/debug.
     *
     * @param joinPoint provides method metadata and arguments.
     */
    @Before("serviceLayerMethods()")
    public void logBeforeServiceMethod(JoinPoint joinPoint) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        log.debug("→ ENTERING {}.{}() | args: {}", className, methodName,
                Arrays.toString(joinPoint.getArgs()));
    }

    /**
     * @After — executes AFTER the method exits (success or exception).
     * Equivalent to a "finally" block — always runs.
     */
    @After("serviceLayerMethods()")
    public void logAfterServiceMethod(JoinPoint joinPoint) {
        log.debug("← EXITING  {}.{}()",
                joinPoint.getSignature().getDeclaringType().getSimpleName(),
                joinPoint.getSignature().getName());
    }

    /**
     * @AfterReturning — runs only on successful (non-exception) return.
     * The "returning" attribute binds the actual return value to the parameter.
     */
    @AfterReturning(pointcut = "controllerLayerMethods()", returning = "result")
    public void logAfterReturning(JoinPoint joinPoint, Object result) {
        if (result != null) {
            log.debug("← Controller '{}' returned: {}", joinPoint.getSignature().getName(), result);
        }
    }

    /**
     * @AfterThrowing — runs only when the method throws an exception.
     * The exception still propagates; this only adds a side-effect log.
     * "throwing" binds the thrown exception to the parameter.
     */
    @AfterThrowing(pointcut = "serviceLayerMethods()", throwing = "exception")
    public void logAfterThrowing(JoinPoint joinPoint, Throwable exception) {
        log.error("✗ Exception in {}.{}() | {}: {}",
                joinPoint.getSignature().getDeclaringType().getSimpleName(),
                joinPoint.getSignature().getName(),
                exception.getClass().getSimpleName(),
                exception.getMessage());
    }

    /**
     * @Around — the most powerful advice. Wraps the entire method call.
     * ProceedingJoinPoint.proceed() invokes the actual target method.
     * Used here to measure execution time for @LogExecutionTime-annotated methods.
     *
     * @param pjp the join point with proceed() capability.
     * @return the return value of the target method.
     * @throws Throwable propagates any exception from the target method.
     */
    @Around("logExecutionTimeAnnotated()")
    public Object measureExecutionTime(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        LogExecutionTime annotation = sig.getMethod().getAnnotation(LogExecutionTime.class);
        String label = annotation.description().isBlank()
                ? sig.getDeclaringType().getSimpleName() + "." + sig.getName() + "()"
                : annotation.description();

        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();  // ← actual method call
            log.info("⏱ [{}] completed in {} ms", label, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable t) {
            log.error("⏱ [{}] FAILED after {} ms | {}", label, System.currentTimeMillis() - start, t.getMessage());
            throw t;
        }
    }

    /**
     * @Around for controller layer — logs HTTP request entry and exit timing.
     */
    @Around("controllerLayerMethods()")
    public Object logControllerMethod(ProceedingJoinPoint pjp) throws Throwable {
        String method = pjp.getSignature().getName();
        String cls    = pjp.getSignature().getDeclaringType().getSimpleName();
        long start    = System.currentTimeMillis();
        log.info("▶ REST Request  → {}.{}()", cls, method);
        Object result = pjp.proceed();
        log.info("◀ REST Response ← {}.{}() in {} ms", cls, method, System.currentTimeMillis() - start);
        return result;
    }
}
