package io.github.observablejourneys.sanitize;

import io.github.observablejourneys.LogHelper;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end check that sensitive values never reach the structured output of
 * an event.
 */
class SensitiveAttributesAreNeverLoggedTest {

    private static final Logger LOG = LoggerFactory.getLogger(SensitiveAttributesAreNeverLoggedTest.class);

    @Test
    void sensitiveValuesAreNotPresentInJsonOutput() {
        String json = LogHelper.entry(LOG, this)
                .field("password", "s3cr3t")
                .field("authorization", "Bearer super-secret-token")
                .field("email", "user@example.test")
                .flowId("flow-1")
                .toJson();

        assertThat(json).doesNotContain("s3cr3t");
        assertThat(json).doesNotContain("super-secret-token");
        assertThat(json).doesNotContain("user@example.test");

        // Non-sensitive context is preserved, and the sanitized marker is set.
        assertThat(json).contains("\"flowId\":\"flow-1\"");
        assertThat(json).contains("\"sanitized\":true");
        assertThat(json).contains("\"password\":\"***\"");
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
