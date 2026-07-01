package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Records an outbound call to an external dependency. Emitted at {@code INFO}.
 */
public class CallLogEvent extends BaseLogEvent<CallLogEvent> {

    public CallLogEvent(Logger logger, String operation) {
        super(logger, LogTag.CALL, operation);
    }

    @Override
    protected CallLogEvent self() {
        return this;
    }

    /**
     * Captures the current timestamp, emits this call event, and returns the
     * timestamp so it can later be passed to {@link #since(long)} on the
     * matching call-response event.
     *
     * @return the start timestamp in milliseconds
     */
    public long emitAndStart() {
        long start = System.currentTimeMillis();
        emit();
        return start;
    }
}
