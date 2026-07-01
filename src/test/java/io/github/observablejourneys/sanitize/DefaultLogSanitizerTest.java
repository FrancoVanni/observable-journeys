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
    void redactsPasswordsWithPartialMask() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");
        input.put("token", "abc.def.ghi");

        Map<String, Object> result = sanitizer.sanitize(input);

        // Generic: first + *** + last
        assertThat((String) result.get("password")).isEqualTo("s***t");
        assertThat((String) result.get("token")).isEqualTo("a***i");
        assertThat(result).containsEntry(DefaultLogSanitizer.FIELD_SANITIZED, Boolean.TRUE);
    }

    @Test
    void redactsEmailsShowingFirstCharAndDomain() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("email", "john@example.com");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("email", "j***@example.com");
    }

    @Test
    void redactsNumericValuesShowingLastFour() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("cardNumber", "4111222233334444");
        input.put("dni", "30111222");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("cardNumber", "***4444");
        assertThat(result).containsEntry("dni", "***1222");
    }

    @Test
    void redactsShortValuesToFullMask() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("cvv", "123");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("cvv", "***");
    }

    @Test
    void leavesSafeKeysUntouched() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("channel", "web");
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
        input.put("Authorization", "Bearer super-secret-token");
        input.put("cardNumber", "4111222233334444");

        Map<String, Object> result = sanitizer.sanitize(input);

        // Authorization is generic (not email, not numeric): first + *** + last
        assertThat((String) result.get("Authorization")).startsWith("B").endsWith("n");
        assertThat((String) result.get("Authorization")).contains("***");
        // cardNumber is numeric: ***last4
        assertThat(result).containsEntry("cardNumber", "***4444");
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
