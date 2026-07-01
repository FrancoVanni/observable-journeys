package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Marks the entry into a unit of work. Emitted at {@code INFO}.
 */
public class EntryLogEvent extends BaseLogEvent<EntryLogEvent> {

    public EntryLogEvent(Logger logger, String operation) {
        super(logger, LogTag.ENTRY, operation);
    }

    @Override
    protected EntryLogEvent self() {
        return this;
    }

    /**
     * Captures the current timestamp, emits this entry event, and returns the
     * timestamp so it can later be passed to {@link #since(long)} on the
     * matching exit event.
     *
     * @return the start timestamp in milliseconds
     */
    public long emitAndStart() {
        long start = System.currentTimeMillis();
        emit();
        return start;
    }
}
