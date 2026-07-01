package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Records a warning within a unit of work. Emitted at {@code WARN}.
 */
public class WarnLogEvent extends BaseLogEvent<WarnLogEvent> {

    public WarnLogEvent(Logger logger, String operation) {
        super(logger, LogTag.WARN, operation);
    }

    @Override
    protected WarnLogEvent self() {
        return this;
    }
}
