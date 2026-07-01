package io.github.observablejourneys.sanitize;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Decides which field keys are sensitive and how they should be transformed.
 *
 * <p>A policy pairs a set of sensitive keys (matched case-insensitively) with a
 * {@link SanitizationMode}. The default policy uses {@link DefaultSensitiveKeys}
 * with {@link SanitizationMode#REDACT}.
 */
public final class SanitizationPolicy {

    private final Set<String> sensitiveKeys;
    private final SanitizationMode mode;

    /**
     * Creates a policy.
     *
     * @param sensitiveKeys keys to treat as sensitive (compared lowercased)
     * @param mode          how to transform sensitive values
     */
    public SanitizationPolicy(Set<String> sensitiveKeys, SanitizationMode mode) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String key : sensitiveKeys) {
            if (key != null) {
                normalized.add(key.toLowerCase(Locale.ROOT));
            }
        }
        this.sensitiveKeys = normalized;
        this.mode = mode;
    }

    /** The default policy: default sensitive keys, {@code REDACT} mode. */
    public static SanitizationPolicy defaultPolicy() {
        return new SanitizationPolicy(DefaultSensitiveKeys.KEYS, SanitizationMode.REDACT);
    }

    /** Whether the given field key is considered sensitive. */
    public boolean isSensitive(String key) {
        return key != null && sensitiveKeys.contains(key.toLowerCase(Locale.ROOT));
    }

    /** The transformation mode applied to sensitive values. */
    public SanitizationMode mode() {
        return mode;
    }
}
