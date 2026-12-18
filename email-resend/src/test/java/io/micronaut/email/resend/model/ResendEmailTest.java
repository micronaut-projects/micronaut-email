package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false)
class ResendEmailTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendEmail.class));
    }

    @Test
    void serializationUsesResendPropertyNames(JsonMapper jsonMapper) throws IOException {
        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("object", "email");
        expected.put("id", "abc");
        expected.put("to", List.of("a@example.com"));
        expected.put("from", "b@example.com");
        expected.put("created_at", "2023-04-03T22:13:42.674981+00:00");
        expected.put("subject", "Hi");
        expected.put("html", "<p>Hi</p>");
        expected.put("text", "Hi");
        expected.put("cc", List.of("c@example.com"));
        expected.put("bcc", List.of("d@example.com"));
        expected.put("reply_to", List.of("e@example.com"));
        expected.put("last_event", "delivered");
        expected.put("scheduled_at", "2026-10-01T10:15:30Z");
        expected.put("tags", List.of(Map.of("name", "category", "value", "welcome")));

        assertEquals(expected, ModelTestUtils.toMap(jsonMapper, fullEmail()));
    }

    @Test
    void serializationRoundTrip(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = fullEmail();

        assertEquals(email, jsonMapper.readValue(jsonMapper.writeValueAsString(email), ResendEmail.class));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = jsonMapper.readValue("""
            {"object":"email","id":"abc","to":["a@example.com"],"from":"b@example.com","created_at":"2023-04-03T22:13:42.674981+00:00",
            "subject":"Hi","html":"<p>Hi</p>","text":"Hi","cc":["c@example.com"],"bcc":["d@example.com"],"reply_to":["e@example.com"],
            "last_event":"delivered","scheduled_at":"2026-10-01T10:15:30Z","tags":[{"name":"category","value":"welcome"}],"unknown":1}
            """, ResendEmail.class);

        assertEquals(fullEmail(), email);
    }

    @Test
    void listsWithNullElementsAreDeserialized(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = jsonMapper.readValue("{\"id\":\"abc\",\"cc\":[null],\"bcc\":[null],\"reply_to\":[null]}", ResendEmail.class);

        assertEquals(Arrays.asList((String) null), email.cc());
        assertEquals(Arrays.asList((String) null), email.bcc());
        assertEquals(Arrays.asList((String) null), email.replyTo());
    }

    @Test
    void missingFieldsAreDeserializedAsNull(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = jsonMapper.readValue("{\"id\":\"abc\"}", ResendEmail.class);

        assertEquals("abc", email.id());
        assertNull(email.object());
        assertNull(email.to());
        assertNull(email.from());
        assertNull(email.createdAt());
        assertNull(email.subject());
        assertNull(email.html());
        assertNull(email.text());
        assertNull(email.cc());
        assertNull(email.bcc());
        assertNull(email.replyTo());
        assertNull(email.lastEvent());
        assertNull(email.scheduledAt());
        assertNull(email.tags());
    }

    @Test
    void validEmail(Validator validator) {
        assertTrue(validator.validate(fullEmail()).isEmpty());
        assertTrue(validator.validate(email("abc", null)).isEmpty());
    }

    @Test
    void idCannotBeBlank(Validator validator) {
        Set<ConstraintViolation<ResendEmail>> violations = validator.validate(email(" ", null));

        assertEquals(Set.of("id"), ModelTestUtils.propertyPaths(violations));
    }

    @Test
    void validationCascadesToTags(Validator validator) {
        Set<ConstraintViolation<ResendEmail>> violations = validator.validate(email("abc", List.of(new ResendTag("", "welcome"))));

        assertEquals(Set.of("tags[0].name"), ModelTestUtils.propertyPaths(violations));
    }

    private static ResendEmail fullEmail() {
        return new ResendEmail("email", "abc", List.of("a@example.com"), "b@example.com", "2023-04-03T22:13:42.674981+00:00",
            "Hi", "<p>Hi</p>", "Hi", List.of("c@example.com"), List.of("d@example.com"), List.of("e@example.com"),
            "delivered", "2026-10-01T10:15:30Z", List.of(new ResendTag("category", "welcome")));
    }

    private static ResendEmail email(String id, List<ResendTag> tags) {
        return new ResendEmail(null, id, null, null, null, null, null, null, null, null, null, null, null, tags);
    }
}
