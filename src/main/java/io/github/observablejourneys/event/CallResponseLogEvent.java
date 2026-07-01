package io.github.observablejourneys.event;

import io.github.observablejourneys.LogTag;
import org.slf4j.Logger;

/**
 * Records the response to an outbound call. Emitted at {@code INFO}.
 */
public class CallResponseLogEvent extends BaseLogEvent<CallResponseLogEvent> {

    public CallResponseLogEvent(Logger logger, String operation) {
        super(logger, LogTag.CALL_RESPONSE, operation);
    }

    @Override
    protected CallResponseLogEvent self() {
        return this;
    }
}
