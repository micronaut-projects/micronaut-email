package io.micronaut.email.resend.model;

import io.micronaut.core.type.Argument;
import io.micronaut.json.JsonMapper;
import jakarta.validation.ConstraintViolation;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class ModelTestUtils {

    private ModelTestUtils() {
    }

    static <T> Set<String> propertyPaths(Set<ConstraintViolation<T>> violations) {
        return violations.stream()
            .map(violation -> violation.getPropertyPath().toString())
            .collect(Collectors.toSet());
    }

    static Map<String, Object> toMap(JsonMapper jsonMapper, Object value) throws IOException {
        return jsonMapper.readValue(jsonMapper.writeValueAsString(value), Argument.mapOf(String.class, Object.class));
    }
}
