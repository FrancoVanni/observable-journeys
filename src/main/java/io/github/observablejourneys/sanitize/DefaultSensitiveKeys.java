package io.github.observablejourneys.sanitize;

import java.util.Set;

/**
 * The default set of field keys treated as sensitive.
 *
 * <p>Matching is case-insensitive: keys are compared in lowercase form. This
 * list is intentionally small and generic; projects can supply their own set
 * through a {@link SanitizationPolicy}.
 */
public final class DefaultSensitiveKeys {

    /** Lowercased sensitive key names. */
    public static final Set<String> KEYS = Set.of(
            "password",
            "token",
            "authorization",
            "email",
            "username",
            "phone",
            "dni",
            "document",
            "cardnumber",
            "cvv",
            "accesstoken",
            "refreshtoken",
            "sessionid"
    );

    private DefaultSensitiveKeys() {
        // Constants holder.
    }
}
