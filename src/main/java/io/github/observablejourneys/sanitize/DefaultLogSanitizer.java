package io.github.observablejourneys.sanitize;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Default {@link LogSanitizer} that applies a {@link SanitizationPolicy} to each
 * field.
 *
 * <p>Behaviour:
 * <ul>
 *   <li>non-sensitive keys are copied unchanged;</li>
 *   <li>sensitive keys are redacted to {@code "***"} or replaced by a stable
 *       SHA-256 hash, depending on the policy mode;</li>
 *   <li>when at least one field is transformed, a {@code sanitized=true} marker
 *       is added.</li>
 * </ul>
 *
 * <p>The field key used to record the sanitization marker.
 */
public final class DefaultLogSanitizer implements LogSanitizer {

    /** Field key added when at least one value was sanitized. */
    public static final String FIELD_SANITIZED = "sanitized";
    /** Mask used in {@link SanitizationMode#REDACT} mode. */
    public static final String REDACTED = "***";

    private final SanitizationPolicy policy;

    public DefaultLogSanitizer(SanitizationPolicy policy) {
        this.policy = policy;
    }

    /** Creates a sanitizer using {@link SanitizationPolicy#defaultPolicy()}. */
    public DefaultLogSanitizer() {
        this(SanitizationPolicy.defaultPolicy());
    }

    @Override
    public Map<String, Object> sanitize(Map<String, Object> fields) {
        Map<String, Object> result = new LinkedHashMap<>();
        boolean sanitizedAny = false;

        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if (value != null && policy.mode() != SanitizationMode.NONE && policy.isSensitive(key)) {
                result.put(key, transform(value));
                sanitizedAny = true;
            } else {
                result.put(key, value);
            }
        }

        if (sanitizedAny) {
            result.put(FIELD_SANITIZED, Boolean.TRUE);
        }
        return result;
    }

    private Object transform(Object value) {
        return switch (policy.mode()) {
            case HASH -> hash(String.valueOf(value));
            case REDACT -> REDACTED;
            case NONE -> value; // unreachable given the guard above
        };
    }

    private static String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available; fall back to redaction if not.
            return REDACTED;
        }
    }
}
