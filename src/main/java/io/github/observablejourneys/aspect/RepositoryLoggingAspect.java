package io.github.observablejourneys.aspect;

import io.github.observablejourneys.LogHelper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Conceptual example of an aspect that emits {@code CALL} / {@code CALL_RESPONSE}
 * / {@code FAIL} events around repository methods.
 *
 * <p>Notes:
 * <ul>
 *   <li>The pointcut below is <strong>conceptual</strong>. In a real project you
 *       would adapt it to your own package and naming conventions.</li>
 *   <li>Instrumenting repositories with AOP can be useful to capture dependency
 *       latency cheaply, but it does <strong>not</strong> replace measuring the
 *       full flow from the use case or entrypoint. The aspect only sees a single
 *       method call, not the journey around it.</li>
 *   <li>This class is provided as a reference and is not wired into any Spring
 *       context here.</li>
 * </ul>
 */
@Aspect
public class RepositoryLoggingAspect {

    private static final Logger LOG = LoggerFactory.getLogger(RepositoryLoggingAspect.class);

    /**
     * Wraps repository method invocations with call/response logging.
     *
     * <p>The pointcut targets types whose name ends in {@code Repository} inside
     * the example package. Replace it with your own package in a real project.
     */
    @Around("execution(* io.github.observablejourneys.example..*Repository.*(..))")
    public Object aroundRepositoryCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String dependency = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String method = joinPoint.getSignature().getName();

        long started = LogHelper.call(LOG, dependency)
                .dependency(dependency)
                .method(method)
                .emitAndStart();

        try {
            Object result = joinPoint.proceed();

            // A technical response came back; this says nothing about the
            // business outcome.
            LogHelper.callResponse(LOG, dependency)
                    .dependency(dependency)
                    .method(method)
                    .status("ok")
                    .since(started)
                    .emit();
            return result;
        } catch (Throwable t) {
            LogHelper.fail(LOG, dependency, method)
                    .dependency(dependency)
                    .errorCode("ERR_DEPENDENCY")
                    .since(started)
                    .cause(t)
                    .emit();
            throw t;
        }
    }
}
