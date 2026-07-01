package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Marks the exit from a unit of work. Emitted at {@code INFO}.
 */
public class ExitLogEvent extends BaseLogEvent<ExitLogEvent> {

    public ExitLogEvent(Logger logger, String operation) {
        super(logger, LogTag.EXIT, operation);
    }

    @Override
    protected ExitLogEvent self() {
        return this;
    }
}
