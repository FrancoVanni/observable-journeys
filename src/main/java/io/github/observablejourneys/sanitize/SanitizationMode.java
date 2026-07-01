package io.github.observablejourneys.sanitize;

/**
 * How a sensitive field value is transformed before it is logged.
 */
public enum SanitizationMode {

    /** Leave the value untouched. */
    NONE,

    /** Replace the value with a fixed mask ({@code "***"}). */
    REDACT,

    /** Replace the value with a stable, non-reversible hash. */
    HASH
}
