package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false)
class ResendTagTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendTag.class));
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        assertEquals("{\"name\":\"category\",\"value\":\"welcome\"}",
            jsonMapper.writeValueAsString(new ResendTag("category", "welcome")));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        ResendTag tag = jsonMapper.readValue("{\"name\":\"category\",\"value\":\"welcome\"}", ResendTag.class);
        assertEquals(new ResendTag("category", "welcome"), tag);
    }

    @Test
    void validTag(Validator validator) {
        assertTrue(validator.validate(new ResendTag("category", "welcome")).isEmpty());
    }

    @Test
    void nameAndValueCannotBeBlank(Validator validator) {
        Set<ConstraintViolation<ResendTag>> violations = validator.validate(new ResendTag("", " "));
        assertEquals(2, violations.size());
        assertEquals(Set.of("name", "value"), ModelTestUtils.propertyPaths(violations));
    }
}
