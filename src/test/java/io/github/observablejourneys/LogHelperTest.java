package io.github.observablejourneys;

import io.github.observablejourneys.event.BaseLogEvent;
import io.github.observablejourneys.event.EntryLogEvent;
import io.github.observablejourneys.event.ExitLogEvent;
import io.github.observablejourneys.event.FailLogEvent;
import io.github.observablejourneys.event.StepLogEvent;
import io.github.observablejourneys.event.WarnLogEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for the {@link LogHelper} factory and its operation/stage resolution.
 */
class LogHelperTest {

    private static final Logger LOG = LoggerFactory.getLogger(LogHelperTest.class);

    @Test
    void factoryReturnsExpectedEventTypes() {
        assertThat(LogHelper.entry(LOG, this)).isInstanceOf(EntryLogEvent.class);
        assertThat(LogHelper.exit(LOG, this)).isInstanceOf(ExitLogEvent.class);
        assertThat(LogHelper.step(LOG, "load")).isInstanceOf(StepLogEvent.class);
        assertThat(LogHelper.fail(LOG, this, "persist")).isInstanceOf(FailLogEvent.class);
        assertThat(LogHelper.warn(LOG, this, "validate")).isInstanceOf(WarnLogEvent.class);
    }

    @Test
    void operationResolvesFromObjectStringAndNull() {
        assertThat(LogHelper.entry(LOG, this).operation())
                .isEqualTo("LogHelperTest");
        assertThat(LogHelper.entry(LOG, "customOperation").operation())
                .isEqualTo("customOperation");
        assertThat(LogHelper.entry(LOG, null).operation())
                .isEqualTo("unknown");
    }

    @Test
    void stepNameFallsBackToUnknownStepWhenBlank() {
        assertThat(LogHelper.step(LOG, "  ").operation()).isEqualTo("unknown_step");
        assertThat(LogHelper.step(LOG, null).operation()).isEqualTo("unknown_step");
    }

    @Test
    void stageIsLoadedAutomaticallyForFailAndWarn() {
        FailLogEvent fail = LogHelper.fail(LOG, this, "persist");
        WarnLogEvent warn = LogHelper.warn(LOG, this, "validate");

        assertThat(fail.fields()).containsEntry("stage", "persist");
        assertThat(warn.fields()).containsEntry("stage", "validate");
    }

    @Test
    void blankStageIsNotLoaded() {
        FailLogEvent fail = LogHelper.fail(LOG, this, "  ");

        assertThat(fail.fields()).doesNotContainKey("stage");
    }

    @Test
    void everyEventCarriesLogTagAndOperation() {
        BaseLogEvent<?> event = LogHelper.entry(LOG, this);

        assertThat(event.fields()).containsEntry(BaseLogEvent.FIELD_LOG_TAG, LogTag.ENTRY);
        assertThat(event.fields()).containsEntry(BaseLogEvent.FIELD_OPERATION, "LogHelperTest");
    }
}
