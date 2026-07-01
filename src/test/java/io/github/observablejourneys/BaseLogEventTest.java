package io.github.observablejourneys;

import io.github.observablejourneys.event.BaseLogEvent;
import io.github.observablejourneys.event.EntryLogEvent;
import io.github.observablejourneys.event.ExitLogEvent;
import io.github.observablejourneys.event.FailLogEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Tests for the fluent behaviour of {@link BaseLogEvent} and its subtypes.
 */
class BaseLogEventTest {

    private static final Logger LOG = LoggerFactory.getLogger(BaseLogEventTest.class);

    @Test
    void builderChainsFieldsAndKeepsConcreteType() {
        EntryLogEvent event = LogHelper.entry(LOG, this)
                .requestId("req-1")
                .flowId("flow-1")
                .field("channel", "web");

        assertThat(event.fields())
                .containsEntry("requestId", "req-1")
                .containsEntry("flowId", "flow-1")
                .containsEntry("channel", "web");
    }

    @Test
    void nullKeysAndValuesAreIgnored() {
        EntryLogEvent event = LogHelper.entry(LOG, this)
                .field(null, "value")
                .field("key", null)
                .requestId(null);

        assertThat(event.fields()).doesNotContainKey("key");
        assertThat(event.fields()).doesNotContainKey("requestId");
    }

    @Test
    void sinceAddsDurationMs() {
        long start = System.currentTimeMillis() - 25;

        ExitLogEvent event = LogHelper.exit(LOG, this).since(start);

        Object duration = event.fields().get(BaseLogEvent.FIELD_DURATION_MS);
        assertThat(duration).isInstanceOf(Long.class);
        assertThat((Long) duration).isGreaterThanOrEqualTo(25L);
    }

    @Test
    void emitAndStartReturnsTimestampAndEmits() {
        long before = System.currentTimeMillis();

        long start = LogHelper.entry(LOG, this).requestId("req-1").emitAndStart();

        assertThat(start).isGreaterThanOrEqualTo(before);
    }

    @Test
    void failCauseStoresThrowable() {
        RuntimeException boom = new RuntimeException("boom");

        FailLogEvent event = LogHelper.fail(LOG, this, "persist").cause(boom);

        assertThat(event.cause()).isSameAs(boom);
    }

    @Test
    void emitDoesNotThrowWhenLoggerIsNull() {
        assertThatCode(() -> LogHelper.entry(null, this)
                .requestId("req-1")
                .emit())
                .doesNotThrowAnyException();

        assertThatCode(() -> LogHelper.fail(null, this, "persist")
                .cause(new RuntimeException("boom"))
                .emit())
                .doesNotThrowAnyException();
    }
}
