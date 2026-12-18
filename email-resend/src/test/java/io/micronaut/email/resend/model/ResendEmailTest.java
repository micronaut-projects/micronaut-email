package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@MicronautTest(startApplication = false)
class ResendEmailTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendEmail.class));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = jsonMapper.readValue("""
            {"object":"email","id":"abc","to":["a@example.com"],"from":"b@example.com","created_at":"2023-04-03T22:13:42.674981+00:00",
            "subject":"Hi","html":"<p>Hi</p>","text":"Hi","cc":["c@example.com"],"bcc":["d@example.com"],"reply_to":["e@example.com"],
            "last_event":"delivered","scheduled_at":"2026-10-01T10:15:30Z","tags":[{"name":"category","value":"welcome"}],"unknown":1}
            """, ResendEmail.class);

        assertEquals(new ResendEmail("email", "abc", List.of("a@example.com"), "b@example.com", "2023-04-03T22:13:42.674981+00:00",
            "Hi", "<p>Hi</p>", "Hi", List.of("c@example.com"), List.of("d@example.com"), List.of("e@example.com"),
            "delivered", "2026-10-01T10:15:30Z", List.of(new ResendTag("category", "welcome"))), email);
    }

    @Test
    void missingFieldsAreDeserializedAsNull(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = jsonMapper.readValue("{\"id\":\"abc\"}", ResendEmail.class);

        assertEquals("abc", email.id());
        assertNull(email.to());
        assertNull(email.lastEvent());
        assertNull(email.tags());
    }

    @Test
    void serialization(JsonMapper jsonMapper) throws IOException {
        ResendEmail email = new ResendEmail("email", "abc", List.of("a@example.com"), null, null, null, null, null,
            null, null, null, "delivered", null, null);

        assertEquals("abc", jsonMapper.readValue(jsonMapper.writeValueAsString(email), ResendEmail.class).id());
        assertEquals("delivered", jsonMapper.readValue(jsonMapper.writeValueAsString(email), ResendEmail.class).lastEvent());
    }
}
