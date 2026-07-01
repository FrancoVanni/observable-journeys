package io.github.observablejourneys.event;

import java.util.Map;

/**
 * Minimal, dependency-free renderer that serializes a field map as a valid JSON
 * object.
 *
 * <p>Supported value types:
 * <ul>
 *   <li>{@code null} → {@code null}</li>
 *   <li>{@link Number} and {@link Boolean} → JSON literal</li>
 *   <li>{@link CharSequence} → escaped JSON string</li>
 *   <li>anything else → escaped {@code toString()} string</li>
 * </ul>
 *
 * <p>This is intentionally small: it handles the flat, scalar field maps that
 * journey events produce. It is not a general-purpose JSON library and does not
 * handle nested objects or arrays.
 */
final class EventRenderer {

    private EventRenderer() {
        // Utility class.
    }

    /**
     * Renders the given fields as a JSON object string. Insertion order is
     * preserved when the map preserves it (events use a {@code LinkedHashMap}).
     */
    static String toJson(Map<String, Object> fields) {
        StringBuilder sb = new StringBuilder(64);
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            writeString(sb, entry.getKey());
            sb.append(':');
            writeValue(sb, entry.getValue());
        }
        sb.append('}');
        return sb.toString();
    }

    private static void writeValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof Number || value instanceof Boolean) {
            // Emit numbers and booleans as bare JSON literals.
            sb.append(value);
        } else if (value instanceof CharSequence cs) {
            writeString(sb, cs.toString());
        } else {
            // Safe fallback: escaped toString().
            writeString(sb, String.valueOf(value));
        }
    }

    private static void writeString(StringBuilder sb, String raw) {
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        // Other control characters as \\u00XX.
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
