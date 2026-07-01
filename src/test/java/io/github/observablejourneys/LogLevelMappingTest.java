package io.github.observablejourneys;

import org.junit.jupiter.api.Test;
import org.slf4j.event.Level;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that each {@link LogTag} maps to its documented SLF4J level.
 */
class LogLevelMappingTest {

    @Test
    void tagsMapToExpectedLevels() {
        assertThat(LogTag.ENTRY.level()).isEqualTo(Level.INFO);
        assertThat(LogTag.EXIT.level()).isEqualTo(Level.INFO);
        assertThat(LogTag.STEP.level()).isEqualTo(Level.INFO);
        assertThat(LogTag.CALL.level()).isEqualTo(Level.INFO);
        assertThat(LogTag.CALL_RESPONSE.level()).isEqualTo(Level.INFO);
        assertThat(LogTag.WARN.level()).isEqualTo(Level.WARN);
        assertThat(LogTag.FAIL.level()).isEqualTo(Level.ERROR);
    }
}
