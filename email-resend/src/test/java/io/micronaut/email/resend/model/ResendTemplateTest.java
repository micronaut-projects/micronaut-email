package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false)
class ResendTemplateTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendTemplate.class));
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        assertEquals(
            Map.of("id", "welcome", "variables", Map.of("name", "Sergio", "seats", 3)),
            ModelTestUtils.toMap(jsonMapper, new ResendTemplate("welcome", Map.of("name", "Sergio", "seats", 3)))
        );
    }

    @Test
    void emptyVariablesAreOmitted(JsonMapper jsonMapper) throws IOException {
        assertEquals("{\"id\":\"welcome\"}", jsonMapper.writeValueAsString(new ResendTemplate("welcome", null)));
        assertEquals("{\"id\":\"welcome\"}", jsonMapper.writeValueAsString(new ResendTemplate("welcome", Map.of())));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        ResendTemplate template = jsonMapper.readValue(
            "{\"id\":\"welcome\",\"variables\":{\"name\":\"Sergio\",\"seats\":3}}", ResendTemplate.class);
        assertEquals("welcome", template.id());
        assertEquals(Map.of("name", "Sergio", "seats", 3), template.variables());
    }

    @Test
    void variablesAreOptional(JsonMapper jsonMapper) throws IOException {
        ResendTemplate template = jsonMapper.readValue("{\"id\":\"welcome\"}", ResendTemplate.class);
        assertEquals("welcome", template.id());
        assertNull(template.variables());
    }

    @Test
    void validTemplate(Validator validator) {
        assertTrue(validator.validate(new ResendTemplate("welcome", null)).isEmpty());
    }

    @Test
    void idCannotBeBlank(Validator validator) {
        Set<ConstraintViolation<ResendTemplate>> violations = validator.validate(new ResendTemplate("", null));
        assertEquals(Set.of("id"), ModelTestUtils.propertyPaths(violations));
    }
}
