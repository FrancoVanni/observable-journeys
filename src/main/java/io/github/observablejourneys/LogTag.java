package io.github.observablejourneys;

import org.slf4j.event.Level;

/**
 * The set of structured log event types in the observable-journeys standard.
 *
 * <p>Each tag carries the SLF4J {@link Level} at which events of that type are
 * emitted, keeping the mapping between event semantics and log severity in one
 * place.
 */
public enum LogTag {

    /** Entry into a unit of work. */
    ENTRY(Level.INFO),

    /** Exit from a unit of work. */
    EXIT(Level.INFO),

    /** A meaningful step within a unit of work. */
    STEP(Level.INFO),

    /** An outbound call to an external dependency. */
    CALL(Level.INFO),

    /** The response to an outbound call. */
    CALL_RESPONSE(Level.INFO),

    /** A failure within a unit of work. */
    FAIL(Level.ERROR),

    /** A warning within a unit of work. */
    WARN(Level.WARN);

    private final Level level;

    LogTag(Level level) {
        this.level = level;
    }

    /** SLF4J level at which events of this type are emitted. */
    public Level level() {
        return level;
    }
}
