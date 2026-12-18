package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false)
class ResendErrorTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendError.class));
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        assertEquals(
            Map.of("statusCode", 422, "name", "validation_error", "message", "Invalid `from` field."),
            ModelTestUtils.toMap(jsonMapper, new ResendError(422, "validation_error", "Invalid `from` field."))
        );
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        assertEquals(new ResendError(422, "validation_error", "Invalid `from` field."),
            jsonMapper.readValue("{\"statusCode\":422,\"name\":\"validation_error\",\"message\":\"Invalid `from` field.\",\"unknown\":true}",
                ResendError.class));
    }

    @Test
    void missingFieldsAreDeserializedAsNull(JsonMapper jsonMapper) throws IOException {
        assertEquals(new ResendError(null, null, "API key is invalid"),
            jsonMapper.readValue("{\"message\":\"API key is invalid\"}", ResendError.class));
    }

    @Test
    void validation(Validator validator) {
        assertTrue(validator.validate(new ResendError(null, null, null)).isEmpty());
    }
}
