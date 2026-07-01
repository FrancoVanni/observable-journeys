package io.github.observablejourneys;

import io.github.observablejourneys.event.CallLogEvent;
import io.github.observablejourneys.event.CallResponseLogEvent;
import io.github.observablejourneys.event.EntryLogEvent;
import io.github.observablejourneys.event.ExitLogEvent;
import io.github.observablejourneys.event.FailLogEvent;
import io.github.observablejourneys.event.StepLogEvent;
import io.github.observablejourneys.event.WarnLogEvent;
import org.slf4j.Logger;

/**
 * Static factory for creating structured log events.
 *
 * <p>Each method returns a fluent event builder. The {@code operation} carried
 * by each event is resolved from the supplied source:
 * <ul>
 *   <li>a {@code String} source is used verbatim;</li>
 *   <li>any other object uses its simple class name;</li>
 *   <li>a null source resolves to {@code "unknown"}.</li>
 * </ul>
 */
public final class LogHelper {

    static final String UNKNOWN = "unknown";
    static final String UNKNOWN_STEP = "unknown_step";

    private LogHelper() {
        // Utility class.
    }

    /** Creates an entry event for the given source. */
    public static EntryLogEvent entry(Logger log, Object source) {
        return new EntryLogEvent(log, resolveOperation(source));
    }

    /** Creates an exit event for the given source. */
    public static ExitLogEvent exit(Logger log, Object source) {
        return new ExitLogEvent(log, resolveOperation(source));
    }

    /** Creates a step event named after the given step. */
    public static StepLogEvent step(Logger log, String stepName) {
        return new StepLogEvent(log, resolveStep(stepName));
    }

    /** Creates a call event for the given source. */
    public static CallLogEvent call(Logger log, Object source) {
        return new CallLogEvent(log, resolveOperation(source));
    }

    /** Creates a call-response event for the given source. */
    public static CallResponseLogEvent callResponse(Logger log, Object source) {
        return new CallResponseLogEvent(log, resolveOperation(source));
    }

    /**
     * Creates a fail event for the given source. When {@code stage} is not null
     * or blank, it is loaded automatically as the {@code stage} field.
     */
    public static FailLogEvent fail(Logger log, Object source, String stage) {
        FailLogEvent event = new FailLogEvent(log, resolveOperation(source));
        if (isPresent(stage)) {
            event.stage(stage);
        }
        return event;
    }

    /**
     * Creates a warn event for the given source. When {@code stage} is not null
     * or blank, it is loaded automatically as the {@code stage} field.
     */
    public static WarnLogEvent warn(Logger log, Object source, String stage) {
        WarnLogEvent event = new WarnLogEvent(log, resolveOperation(source));
        if (isPresent(stage)) {
            event.stage(stage);
        }
        return event;
    }

    static String resolveOperation(Object source) {
        if (source == null) {
            return UNKNOWN;
        }
        if (source instanceof String s) {
            return s;
        }
        return source.getClass().getSimpleName();
    }

    static String resolveStep(String stepName) {
        if (stepName == null || stepName.isBlank()) {
            return UNKNOWN_STEP;
        }
        return stepName;
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
