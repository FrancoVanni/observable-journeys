package io.github.observablejourneys.sanitize;

import java.util.Set;

/**
 * The default sets of field keys treated as sensitive.
 *
 * <p>Keys are split into two categories:
 * <ul>
 *   <li><strong>Secrets</strong> — values that must never be partially revealed
 *       (passwords, tokens, auth headers). Always fully redacted to
 *       {@code "***"}.</li>
 *   <li><strong>Identifiers</strong> — values that identify a person but where
 *       partial masking is acceptable for debugging (emails, phone numbers,
 *       document numbers).</li>
 * </ul>
 *
 * <p>Matching is case-insensitive: keys are compared in lowercase form.
 */
public final class DefaultSensitiveKeys {

    /**
     * Secrets: full redaction always. No first/last char leak.
     */
    public static final Set<String> SECRETS = Set.of(
            "password",
            "token",
            "authorization",
            "accesstoken",
            "refreshtoken",
            "sessionid",
            "cardnumber",
            "cvv"
    );

    /**
     * Identifiers: partial masking allowed (first char, domain, last 4 digits).
     */
    public static final Set<String> IDENTIFIERS = Set.of(
            "email",
            "username",
            "phone",
            "dni",
            "document"
    );

    /** All sensitive keys combined. */
    public static final Set<String> ALL;

    static {
        var combined = new java.util.HashSet<>(SECRETS);
        combined.addAll(IDENTIFIERS);
        ALL = Set.copyOf(combined);
    }

    private DefaultSensitiveKeys() {
        // Constants holder.
    }
}
