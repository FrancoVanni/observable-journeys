package io.github.observablejourneys;

import io.github.observablejourneys.event.BaseLogEvent;
import io.github.observablejourneys.event.FailLogEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the minimal event schema: every event always carries the required
 * fields, and the structured output is valid JSON containing them.
 */
class JourneyEventSchemaTest {

    private static final Logger LOG = LoggerFactory.getLogger(JourneyEventSchemaTest.class);

    @Test
    void everyEventCarriesRequiredSchemaFields() {
        var fields = LogHelper.entry(LOG, this).fields();

        assertThat(fields).containsKey(BaseLogEvent.FIELD_SCHEMA_VERSION);
        assertThat(fields).containsKey(BaseLogEvent.FIELD_TIMESTAMP);
        assertThat(fields).containsKey(BaseLogEvent.FIELD_LOG_TAG);
        assertThat(fields).containsKey(BaseLogEvent.FIELD_OPERATION);

        assertThat(fields.get(BaseLogEvent.FIELD_SCHEMA_VERSION))
                .isEqualTo(BaseLogEvent.SCHEMA_VERSION);
        assertThat(fields.get(BaseLogEvent.FIELD_OPERATION))
                .isEqualTo("JourneyEventSchemaTest");
    }

    @Test
    void timestampIsPresentAndParseableWithoutComparingValue() {
        Object timestamp = LogHelper.entry(LOG, this).fields().get(BaseLogEvent.FIELD_TIMESTAMP);

        assertThat(timestamp).isInstanceOf(String.class);
        // Parseable as ISO-8601; we do not assert on the actual instant value.
        assertThat((String) timestamp).matches("\\d{4}-\\d{2}-\\d{2}T.*Z");
    }

    @Test
    void jsonOutputIsValidObjectContainingRequiredFields() {
        String json = LogHelper.entry(LOG, this).requestId("req-1").toJson();

        assertThat(json).startsWith("{").endsWith("}");
        assertThat(json).contains("\"schemaVersion\":\"1\"");
        assertThat(json).contains("\"logTag\":\"ENTRY\"");
        assertThat(json).contains("\"operation\":\"JourneyEventSchemaTest\"");
        assertThat(json).contains("\"requestId\":\"req-1\"");
    }

    @Test
    void failEventDerivesErrorTypeFromCauseOnEmit() {
        FailLogEvent event = LogHelper.fail(LOG, this, "persist")
                .cause(new IllegalStateException("boom"));

        event.emit();

        assertThat(event.fields())
                .containsEntry(BaseLogEvent.FIELD_ERROR_TYPE, "IllegalStateException");
    }

    @Test
    void toJsonIncludesErrorTypeWithoutCallingEmit() {
        FailLogEvent event = LogHelper.fail(LOG, this, "persist")
                .cause(new IllegalStateException("boom"));

        String json = event.toJson();

        assertThat(json).contains("\"errorType\":\"IllegalStateException\"");
    }
}
