package io.github.observablejourneys.sanitize;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Decides which field keys are sensitive and how they should be transformed.
 *
 * <p>A policy distinguishes between <em>secrets</em> (always fully redacted) and
 * <em>identifiers</em> (partial masking allowed). The {@link SanitizationMode}
 * only applies to identifiers; secrets are always {@code "***"} regardless of
 * mode.
 */
public final class SanitizationPolicy {

    private final Set<String> secrets;
    private final Set<String> identifiers;
    private final SanitizationMode mode;

    /**
     * Creates a policy.
     *
     * @param secrets     keys that must always be fully redacted
     * @param identifiers keys that allow partial masking
     * @param mode        how to transform identifier values
     */
    public SanitizationPolicy(Set<String> secrets, Set<String> identifiers, SanitizationMode mode) {
        this.secrets = normalize(secrets);
        this.identifiers = normalize(identifiers);
        this.mode = mode;
    }

    /** The default policy: default secrets/identifiers, {@code REDACT} mode. */
    public static SanitizationPolicy defaultPolicy() {
        return new SanitizationPolicy(
                DefaultSensitiveKeys.SECRETS,
                DefaultSensitiveKeys.IDENTIFIERS,
                SanitizationMode.REDACT);
    }

    /** Whether the given key is a secret (full redaction always). */
    public boolean isSecret(String key) {
        return key != null && secrets.contains(key.toLowerCase(Locale.ROOT));
    }

    /** Whether the given key is an identifier (partial masking allowed). */
    public boolean isIdentifier(String key) {
        return key != null && identifiers.contains(key.toLowerCase(Locale.ROOT));
    }

    /** Whether the key is sensitive at all (secret or identifier). */
    public boolean isSensitive(String key) {
        return isSecret(key) || isIdentifier(key);
    }

    /** The transformation mode for identifiers. */
    public SanitizationMode mode() {
        return mode;
    }

    private static Set<String> normalize(Set<String> keys) {
        Set<String> result = new LinkedHashSet<>();
        for (String key : keys) {
            if (key != null) {
                result.add(key.toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }
}
