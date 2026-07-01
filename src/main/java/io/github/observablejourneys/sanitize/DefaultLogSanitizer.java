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
 *   <li><strong>secrets</strong> (passwords, tokens, auth headers) are always
 *       fully redacted to {@code "***"} — no characters leak;</li>
 *   <li><strong>identifiers</strong> (emails, phone, document numbers) are
 *       partially masked: enough for debugging, not enough to identify;</li>
 *   <li>when at least one field is transformed, a {@code sanitized=true} marker
 *       is added.</li>
 * </ul>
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

            if (value == null || policy.mode() == SanitizationMode.NONE) {
                result.put(key, value);
            } else if (policy.isSecret(key)) {
                // Secrets: always full redaction, never reveal any character.
                result.put(key, REDACTED);
                sanitizedAny = true;
            } else if (policy.isIdentifier(key)) {
                // Identifiers: partial masking or hash depending on mode.
                result.put(key, transformIdentifier(String.valueOf(value)));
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

    private Object transformIdentifier(String raw) {
        return switch (policy.mode()) {
            case HASH -> hash(raw);
            case REDACT -> partialMask(raw);
            case NONE -> raw; // unreachable given the guard above
        };
    }

    /**
     * Applies partial masking that preserves enough context for debugging
     * without revealing the full sensitive value.
     * <ul>
     *   <li>Email ({@code x@y}): first char + {@code ***} + {@code @domain}</li>
     *   <li>Numeric (4+ digits): {@code ***} + last 4 characters</li>
     *   <li>Short values (≤3 chars): full redaction {@code ***}</li>
     *   <li>Everything else: first char + {@code ***} + last char</li>
     * </ul>
     */
    private static String partialMask(String raw) {
        if (raw.isEmpty()) {
            return REDACTED;
        }

        // Email pattern: anything with exactly one '@' and something after it.
        int atIndex = raw.indexOf('@');
        if (atIndex > 0 && atIndex < raw.length() - 1 && raw.indexOf('@', atIndex + 1) == -1) {
            return raw.charAt(0) + "***" + raw.substring(atIndex);
        }

        // Numeric-ish values (IDs, card numbers, documents): show last 4.
        if (raw.length() >= 4 && raw.chars().filter(Character::isDigit).count() >= raw.length() / 2) {
            return "***" + raw.substring(raw.length() - 4);
        }

        // Short values: full redact to avoid leaking almost everything.
        if (raw.length() <= 3) {
            return REDACTED;
        }

        // Generic: first + *** + last.
        return raw.charAt(0) + "***" + raw.charAt(raw.length() - 1);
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
