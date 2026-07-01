package io.github.observablejourneys.sanitize;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link DefaultLogSanitizer}.
 */
class DefaultLogSanitizerTest {

    // --- Secrets: always full redaction, no character leakage ---

    @ParameterizedTest
    @ValueSource(strings = {"password", "token", "authorization", "accessToken",
            "refreshToken", "sessionId", "cardNumber", "cvv"})
    void secretsAreFullyRedactedWithNoCharacterLeakage(String key) {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put(key, "super-secret-value-12345");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result.get(key)).isEqualTo("***");
        assertThat(result).containsEntry(DefaultLogSanitizer.FIELD_SANITIZED, Boolean.TRUE);
    }

    @Test
    void secretsDoNotLeakFirstOrLastCharacter() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "MyP@ssw0rd!");
        input.put("token", "eyJhbGciOiJIUzI1NiJ9.payload.signature");
        input.put("authorization", "Bearer abc-123-xyz");

        Map<String, Object> result = sanitizer.sanitize(input);

        // All must be exactly "***"
        assertThat(result.get("password")).isEqualTo("***");
        assertThat(result.get("token")).isEqualTo("***");
        assertThat(result.get("authorization")).isEqualTo("***");

        // None should contain any character from the original value
        assertThat((String) result.get("password")).doesNotContain("M", "!");
        assertThat((String) result.get("token")).doesNotContain("e", "e");
    }

    // --- Identifiers: partial masking ---

    @Test
    void emailsShowFirstCharAndDomain() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("email", "john@example.com");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("email", "j***@example.com");
    }

    @Test
    void numericDocumentsShowLastFourDigits() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("dni", "30111222");
        input.put("document", "AB12345678");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("dni", "***1222");
        // document has mixed chars, but ≥50% digits → last 4
        assertThat(result).containsEntry("document", "***5678");
    }

    @Test
    void usernameIsPartiallyMasked() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("username", "johndoe");

        Map<String, Object> result = sanitizer.sanitize(input);

        // Generic partial: first + *** + last
        assertThat(result).containsEntry("username", "j***e");
    }

    @Test
    void phoneShowsLastFourDigits() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("phone", "+5491155667788");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("phone", "***7788");
    }

    // --- Safe keys ---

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

    // --- Modes ---

    @Test
    void hashModeProducesStableNonRawValueForIdentifiers() {
        SanitizationPolicy policy = new SanitizationPolicy(
                DefaultSensitiveKeys.SECRETS, DefaultSensitiveKeys.IDENTIFIERS,
                SanitizationMode.HASH);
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
    void hashModeStillFullyRedactsSecrets() {
        SanitizationPolicy policy = new SanitizationPolicy(
                DefaultSensitiveKeys.SECRETS, DefaultSensitiveKeys.IDENTIFIERS,
                SanitizationMode.HASH);
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer(policy);

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");

        Map<String, Object> result = sanitizer.sanitize(input);

        // Secrets are always "***" even in HASH mode.
        assertThat(result).containsEntry("password", "***");
    }

    @Test
    void noneModeLeavesEverythingUntouched() {
        SanitizationPolicy policy = new SanitizationPolicy(
                DefaultSensitiveKeys.SECRETS, DefaultSensitiveKeys.IDENTIFIERS,
                SanitizationMode.NONE);
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer(policy);

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result).containsEntry("password", "s3cr3t");
        assertThat(result).doesNotContainKey(DefaultLogSanitizer.FIELD_SANITIZED);
    }

    // --- Safety ---

    @Test
    void doesNotMutateInputMap() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("password", "s3cr3t");

        sanitizer.sanitize(input);

        assertThat(input).containsEntry("password", "s3cr3t");
    }

    @Test
    void keyMatchingIsCaseInsensitive() {
        DefaultLogSanitizer sanitizer = new DefaultLogSanitizer();

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("Authorization", "Bearer secret");
        input.put("Email", "alice@example.com");

        Map<String, Object> result = sanitizer.sanitize(input);

        assertThat(result.get("Authorization")).isEqualTo("***");
        assertThat(result.get("Email")).isEqualTo("a***@example.com");
    }
}
