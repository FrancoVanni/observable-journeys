package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import io.github.observablejourneys.sanitize.DefaultLogSanitizer;
import io.github.observablejourneys.sanitize.LogSanitizer;
import org.slf4j.Logger;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base type for all structured log events in the observable-journeys standard.
 *
 * <p>Uses a self-referential type parameter so that the fluent methods declared
 * here return the concrete event type, letting callers chain event-specific
 * methods without casting:
 *
 * <pre>{@code
 * LogHelper.exit(log, this)
 *     .since(start)
 *     .result("SUCCESS")
 *     .emit();
 * }</pre>
 *
 * <p>Logging is best-effort: it must never break the surrounding business flow.
 * Null keys or values are ignored, and {@link #emit()} is a no-op when no
 * logger is available.
 *
 * @param <T> the concrete event subtype
 */
public abstract class BaseLogEvent<T extends BaseLogEvent<T>> {

    /** Field key used to record the event type. */
    public static final String FIELD_LOG_TAG = "logTag";
    /** Field key used to record the logical operation. */
    public static final String FIELD_OPERATION = "operation";
    /** Field key used to record a computed duration in milliseconds. */
    public static final String FIELD_DURATION_MS = "durationMs";
    /** Field key used to record the schema version of the event. */
    public static final String FIELD_SCHEMA_VERSION = "schemaVersion";
    /** Field key used to record the event creation timestamp (ISO-8601, UTC). */
    public static final String FIELD_TIMESTAMP = "timestamp";
    /** Field key used to record the type of an attached error cause. */
    public static final String FIELD_ERROR_TYPE = "errorType";

    /** Current schema version emitted with every event. */
    public static final String SCHEMA_VERSION = "1";

    /** Sanitizer applied to every event's fields before rendering. */
    private static final LogSanitizer SANITIZER = new DefaultLogSanitizer();

    private final Logger logger;
    private final LogTag logTag;
    private final String operation;
    private final Map<String, Object> fields = new LinkedHashMap<>();

    private String message;
    private Throwable cause;

    protected BaseLogEvent(Logger logger, LogTag logTag, String operation) {
        this.logger = logger;
        this.logTag = logTag;
        this.operation = operation;
        // Every event always carries schema version, timestamp, tag and operation.
        this.fields.put(FIELD_SCHEMA_VERSION, SCHEMA_VERSION);
        this.fields.put(FIELD_TIMESTAMP, Instant.now().toString());
        this.fields.put(FIELD_LOG_TAG, logTag);
        this.fields.put(FIELD_OPERATION, operation);
    }

    /**
     * Returns {@code this} as the concrete subtype so fluent chains keep their
     * specific type.
     */
    protected abstract T self();

    /**
     * Adds an arbitrary structured field. Null keys or values are ignored.
     */
    public T field(String key, Object value) {
        if (key != null && value != null) {
            fields.put(key, value);
        }
        return self();
    }

    /** Sets the human-readable message for this event. */
    public T message(String message) {
        this.message = message;
        return self();
    }

    public T result(String result) {
        return field("result", result);
    }

    public T status(String status) {
        return field("status", status);
    }

    public T errorCode(String errorCode) {
        return field("errorCode", errorCode);
    }

    public T stage(String stage) {
        return field("stage", stage);
    }

    public T flowId(String flowId) {
        return field("flowId", flowId);
    }

    public T journeyId(String journeyId) {
        return field("journeyId", journeyId);
    }

    public T requestId(String requestId) {
        return field("requestId", requestId);
    }

    public T traceId(String traceId) {
        return field("traceId", traceId);
    }

    public T dependency(String dependency) {
        return field("dependency", dependency);
    }

    public T method(String method) {
        return field("method", method);
    }

    public T url(String url) {
        return field("url", url);
    }

    /**
     * Computes the elapsed time since {@code startTime} (a value previously
     * obtained from {@code System.currentTimeMillis()}) and stores it as the
     * {@code durationMs} field. The duration is computed once per call.
     *
     * @param startTime start timestamp in milliseconds
     * @return this event
     */
    public T since(long startTime) {
        long durationMs = System.currentTimeMillis() - startTime;
        return field(FIELD_DURATION_MS, durationMs);
    }

    /**
     * Emits this event through SLF4J at the level associated with its
     * {@link LogTag}. Never throws: if no logger is set, this is a no-op.
     */
    public void emit() {
        if (logger == null) {
            return;
        }
        enrichFields();
        String renderedMessage = render();
        switch (logTag.level()) {
            case ERROR -> {
                if (cause != null) {
                    logger.error(renderedMessage, cause);
                } else {
                    logger.error(renderedMessage);
                }
            }
            case WARN -> {
                if (cause != null) {
                    logger.warn(renderedMessage, cause);
                } else {
                    logger.warn(renderedMessage);
                }
            }
            case DEBUG -> logger.debug(renderedMessage);
            case TRACE -> logger.trace(renderedMessage);
            default -> logger.info(renderedMessage);
        }
    }

    /**
     * Builds the human-readable representation written to SLF4J.
     * Format: {@code [TAG] operation | key=val key=val}
     *
     * <p>Fields that are always present ({@code schemaVersion}, {@code timestamp},
     * {@code logTag}, {@code operation}) are not repeated in the key=val tail
     * because they are already expressed in the prefix.
     */
    private String render() {
        enrichFields();
        Map<String, Object> sanitized = SANITIZER.sanitize(fields);

        StringBuilder sb = new StringBuilder(64);
        sb.append('[').append(logTag.name()).append("] ").append(operation);

        // Append non-structural fields as key=val pairs.
        boolean firstPair = true;
        for (Map.Entry<String, Object> entry : sanitized.entrySet()) {
            String key = entry.getKey();
            // Skip fields already expressed in the prefix.
            if (FIELD_SCHEMA_VERSION.equals(key) || FIELD_TIMESTAMP.equals(key)
                    || FIELD_LOG_TAG.equals(key) || FIELD_OPERATION.equals(key)) {
                continue;
            }
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            if (firstPair) {
                sb.append(" | ");
                firstPair = false;
            } else {
                sb.append(' ');
            }
            sb.append(key).append('=').append(value);
        }
        return sb.toString();
    }

    /**
     * Renders the current fields of this event as a JSON object string, after
     * applying the sanitizer. This is the same structured payload written by
     * {@link #emit()} (without the optional message prefix).
     */
    public String toJson() {
        enrichFields();
        return EventRenderer.toJson(SANITIZER.sanitize(fields));
    }

    /**
     * Enriches the field map with derived values that are only known at
     * emission time (e.g. {@code errorType} from the cause). Called by both
     * {@link #emit()} and {@link #toJson()} so they stay consistent.
     */
    private void enrichFields() {
        if (cause != null) {
            fields.putIfAbsent(FIELD_ERROR_TYPE, cause.getClass().getSimpleName());
        }
    }

    /** The event type tag. */
    public LogTag logTag() {
        return logTag;
    }

    /** The logical operation this event belongs to. */
    public String operation() {
        return operation;
    }

    /** The human-readable message, if any. */
    public String message() {
        return message;
    }

    /** The throwable cause, if any. */
    public Throwable cause() {
        return cause;
    }

    /** Sets the throwable cause. Package-private; subtypes expose it as needed. */
    void setCause(Throwable cause) {
        this.cause = cause;
    }

    /**
     * Read-only snapshot of the accumulated fields. Primarily intended for
     * inspection in tests; returns a copy so the internal map stays
     * encapsulated.
     */
    public Map<String, Object> fields() {
        return new LinkedHashMap<>(fields);
    }
}
