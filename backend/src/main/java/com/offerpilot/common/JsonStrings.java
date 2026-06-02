package com.offerpilot.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

public final class JsonStrings {

    private JsonStrings() {
    }

    public static String list(ObjectMapper objectMapper, List<?> value) {
        return write(objectMapper, value == null ? List.of() : value);
    }

    public static String map(ObjectMapper objectMapper, Map<String, ?> value) {
        return write(objectMapper, value == null ? Map.of() : value);
    }

    public static String write(ObjectMapper objectMapper, Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("JSON 序列化失败", exception);
        }
    }

    public static Object read(ObjectMapper objectMapper, String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(value, Object.class);
        } catch (JsonProcessingException exception) {
            return value;
        }
    }
}
