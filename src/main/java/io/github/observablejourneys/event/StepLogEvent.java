package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Records a meaningful step within a unit of work. Emitted at {@code INFO}.
 */
public class StepLogEvent extends BaseLogEvent<StepLogEvent> {

    public StepLogEvent(Logger logger, String operation) {
        super(logger, LogTag.STEP, operation);
    }

    @Override
    protected StepLogEvent self() {
        return this;
    }
}
