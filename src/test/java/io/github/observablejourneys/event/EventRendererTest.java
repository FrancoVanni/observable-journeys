package io.github.observablejourneys.event;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for the minimal JSON {@link EventRenderer}.
 */
class EventRendererTest {

    @Test
    void rendersEmptyMapAsEmptyObject() {
        assertThat(EventRenderer.toJson(new LinkedHashMap<>())).isEqualTo("{}");
    }

    @Test
    void rendersScalarTypesAsJsonLiterals() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("s", "text");
        fields.put("n", 42);
        fields.put("d", 3.5);
        fields.put("b", true);
        fields.put("nil", null);

        assertThat(EventRenderer.toJson(fields))
                .isEqualTo("{\"s\":\"text\",\"n\":42,\"d\":3.5,\"b\":true,\"nil\":null}");
    }

    @Test
    void escapesSpecialCharacters() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("q", "a\"b");
        fields.put("bs", "a\\b");
        fields.put("nl", "a\nb");
        fields.put("tab", "a\tb");

        assertThat(EventRenderer.toJson(fields))
                .isEqualTo("{\"q\":\"a\\\"b\",\"bs\":\"a\\\\b\",\"nl\":\"a\\nb\",\"tab\":\"a\\tb\"}");
    }

    @Test
    void escapesControlCharactersAsUnicode() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("c", "a\u0001b");

        assertThat(EventRenderer.toJson(fields)).isEqualTo("{\"c\":\"a\\u0001b\"}");
    }

    @Test
    void fallsBackToEscapedToStringForOtherTypes() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("obj", new Object() {
            @Override
            public String toString() {
                return "x\"y";
            }
        });

        assertThat(EventRenderer.toJson(fields)).isEqualTo("{\"obj\":\"x\\\"y\"}");
    }
}
