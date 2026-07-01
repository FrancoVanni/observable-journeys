package io.github.observablejourneys.sanitize;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link DefaultLogSanitizer}.
 */
class DefaultLogSanitizerTest {

    @Test
    void redactsSensitiveKeysByDefault() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");
        input.put("token", "abc.def");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("password", "***");
        assertThat(result).containsEntry("token", "***");
        assertThat(result).containsEntry(DefaultLogSanitizer.FIELD_SANITIZED, Boolean.TRUE);
    }

    @Test
    void leavesSafeKeysUntouched() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("country", "XX");
        input.put("status", "ok");
        input.put("errorCode", "ERR_VALIDATION");
        input.put("durationMs", 42L);
        input.put("flowId", "flow-1");
        input.put("operation", "createUser");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsAllEntriesOf(input);
        assertThat(result).doesNotContainKey(DefaultLogSanitizer.FIELD_SANITIZED);
    }

    @Test
    void matchesKeysCaseInsensitively() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("Authorization", "Bearer x");
        input.put("cardNumber", "1234");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("Authorization", "***");
        assertThat(result).containsEntry("cardNumber", "***");
    }

    @Test
    void hashModeProducesStableNonRawValue() {
        SanitizationPolicy policy = new SanitizationPolicy(
                DefaultSensitiveKeys.KEYS, SanitizationMode.HASH);
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer(policy);

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("email", "user@example.test");

        Object first = sanitizer.sanitize(input).get("email");
        Object second = sanitizer.sanitize(input).get("email");

        assertThat(first).isEqualTo(second);
        assertThat(first).isNotEqualTo("user@example.test");
        assertThat((String) first).hasSize(64);
    }

    @Test
    void noneModeLeavesEverythingUntouched() {
        SanitizationPolicy policy = new SanitizationPolicy(
                DefaultSensitiveKeys.KEYS, SanitizationMode.NONE);
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer(policy);

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("password", "s3cr3t");
        assertThat(result).doesNotContainKey(DefaultLogSanitizer.FIELD_SANITIZED);
    }

    @Test
    void doesNotMutateInputMap() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");

        sanitizer.sanitize(input);

        assertThat(input).containsEntry("password", "s3cr3t");
    }
}
