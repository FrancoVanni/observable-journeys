package io.github.observablejourneys.sanitize;

import java.util.Map;

/**
 * Transforms a field map so that sensitive values are not logged in the clear.
 */
public interface LogSanitizer {

    /**
     * Returns a sanitized view of the given fields. Implementations must not
     * mutate the input map and must never throw: logging is best-effort and
     * must not break the business flow.
     *
     * @param fields the original field map
     * @return a new map with sensitive values transformed as needed
     */
    Map<String, Object> sanitize(Map<String, Object> fields);
}
