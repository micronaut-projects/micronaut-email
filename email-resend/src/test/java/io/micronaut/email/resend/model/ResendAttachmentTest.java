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
class ResendAttachmentTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendAttachment.class));
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        ResendAttachment attachment = new ResendAttachment("Y29udGVudA==", "note.txt", null, "text/plain", "note");
        assertEquals(
            Map.of("content", "Y29udGVudA==", "filename", "note.txt", "content_type", "text/plain", "content_id", "note"),
            ModelTestUtils.toMap(jsonMapper, attachment)
        );
    }

    @Test
    void nullFieldsAreOmitted(JsonMapper jsonMapper) throws IOException {
        assertEquals("{\"path\":\"https://example.com/remote.pdf\"}",
            jsonMapper.writeValueAsString(new ResendAttachment(null, null, "https://example.com/remote.pdf", null, null)));
        assertEquals("{}", jsonMapper.writeValueAsString(new ResendAttachment(null, null, null, null, null)));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        ResendAttachment attachment = jsonMapper.readValue(
            "{\"content\":\"Y29udGVudA==\",\"filename\":\"note.txt\",\"path\":\"https://example.com/note.txt\",\"content_type\":\"text/plain\",\"content_id\":\"note\"}",
            ResendAttachment.class);
        assertEquals(new ResendAttachment("Y29udGVudA==", "note.txt", "https://example.com/note.txt", "text/plain", "note"), attachment);
    }

    @Test
    void missingFieldsAreDeserializedAsNull(JsonMapper jsonMapper) throws IOException {
        assertEquals(new ResendAttachment(null, "remote.pdf", null, null, null),
            jsonMapper.readValue("{\"filename\":\"remote.pdf\"}", ResendAttachment.class));
    }

    @Test
    void validation(Validator validator) {
        assertTrue(validator.validate(new ResendAttachment(null, "remote.pdf", "https://example.com/remote.pdf", null, null)).isEmpty());
    }
}
