package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Records a failure within a unit of work. Emitted at {@code ERROR}.
 *
 * <p>When a {@link #cause(Throwable)} is set, the throwable is passed to SLF4J
 * so the stack trace is preserved.
 */
public class FailLogEvent extends BaseLogEvent<FailLogEvent> {

    public FailLogEvent(Logger logger, String operation) {
        super(logger, LogTag.FAIL, operation);
    }

    @Override
    protected FailLogEvent self() {
        return this;
    }

    /**
     * Attaches the throwable that caused the failure so its stack trace is
     * preserved when the event is emitted.
     *
     * @param throwable the cause; may be null
     * @return this event
     */
    public FailLogEvent cause(Throwable throwable) {
        setCause(throwable);
        return this;
    }
}
