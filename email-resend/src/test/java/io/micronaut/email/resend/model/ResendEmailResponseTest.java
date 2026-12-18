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
class ResendEmailResponseTest {

    private static final String ID = "49a3999c-0ce1-4ea6-ab68-afcd6dc2e794";

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendEmailResponse.class));
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        assertEquals("{\"id\":\"" + ID + "\"}", jsonMapper.writeValueAsString(new ResendEmailResponse(ID)));
    }

    @Test
    void deserializationIgnoresUnknownProperties(JsonMapper jsonMapper) throws IOException {
        assertEquals(new ResendEmailResponse(ID),
            jsonMapper.readValue("{\"id\":\"" + ID + "\",\"unknown\":true}", ResendEmailResponse.class));
    }

    @Test
    void validResponse(Validator validator) {
        assertTrue(validator.validate(new ResendEmailResponse(ID)).isEmpty());
    }

    @Test
    void idCannotBeBlank(Validator validator) {
        Set<ConstraintViolation<ResendEmailResponse>> violations = validator.validate(new ResendEmailResponse(""));
        assertEquals(Set.of("id"), ModelTestUtils.propertyPaths(violations));
    }
}
