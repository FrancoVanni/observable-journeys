package io.github.observablejourneys.sanitize;

import io.github.observablejourneys.LogHelper;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end check that sensitive values never reach the structured output of
 * an event, and that partial masking is applied.
 */
class SensitiveAttributesAreNeverLoggedTest {

    private static final Logger LOG = LoggerFactory.getLogger(SensitiveAttributesAreNeverLoggedTest.class);

    @Test
    void sensitiveValuesArePartiallyMaskedInJsonOutput() {
        String json = LogHelper.entry(LOG, this)
                .field("password", "s3cr3t")
                .field("email", "alice@example.com")
                .field("dni", "30111222")
                .flowId("flow-1")
                .toJson();

        // Raw values must never appear.
        assertThat(json).doesNotContain("s3cr3t");
        assertThat(json).doesNotContain("alice@example.com");
        assertThat(json).doesNotContain("30111222");

        // Secrets: full redaction.
        assertThat(json).contains("\"password\":\"***\"");

        // Identifiers: partial masks.
        assertThat(json).contains("a***@example.com");  // email: first char + domain
        assertThat(json).contains("***1222");           // dni: last 4

        // Non-sensitive context preserved.
        assertThat(json).contains("\"flowId\":\"flow-1\"");
        assertThat(json).contains("\"sanitized\":true");
    }

    @Test
    void safeFieldsRemainInOutput() {
        String json = LogHelper.step(LOG, "validate_input")
                .status("ok")
                .errorCode("ERR_VALIDATION")
                .toJson();

        assertThat(json).contains("\"status\":\"ok\"");
        assertThat(json).contains("\"errorCode\":\"ERR_VALIDATION\"");
        assertThat(json).doesNotContain("\"sanitized\"");
    }
}
