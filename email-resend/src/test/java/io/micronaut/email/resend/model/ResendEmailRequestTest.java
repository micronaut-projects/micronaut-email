package io.micronaut.email.resend.model;

import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.json.JsonMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false)
class ResendEmailRequestTest {

    @Test
    void isIntrospected() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendEmailRequest.class));
    }

    @Test
    void serializationOmitsNullAndEmptyFields(JsonMapper jsonMapper) throws IOException {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .subject("Hello")
            .text("Text body")
            .cc(List.of())
            .idempotencyKey("not-serialized")
            .build();

        assertEquals(
            "{\"from\":\"sender@example.com\",\"to\":[\"receiver@example.com\"],\"subject\":\"Hello\",\"text\":\"Text body\"}",
            jsonMapper.writeValueAsString(request)
        );
    }

    @Test
    void emptyTextIsSentToOptOutOfGeneratedPlainText(JsonMapper jsonMapper) throws IOException {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .subject("Hello")
            .html("<p>Hello</p>")
            .text("")
            .build();

        assertEquals(
            "{\"from\":\"sender@example.com\",\"to\":[\"receiver@example.com\"],\"subject\":\"Hello\",\"html\":\"<p>Hello</p>\",\"text\":\"\"}",
            jsonMapper.writeValueAsString(request)
        );
    }

    @Test
    void unsetTextIsOmitted(JsonMapper jsonMapper) throws IOException {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .subject("Hello")
            .html("<p>Hello</p>")
            .build();

        assertEquals(
            "{\"from\":\"sender@example.com\",\"to\":[\"receiver@example.com\"],\"subject\":\"Hello\",\"html\":\"<p>Hello</p>\"}",
            jsonMapper.writeValueAsString(request)
        );
    }

    @Test
    void requestUsesResendPropertyNames(JsonMapper jsonMapper) throws IOException {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("Sender <sender@example.com>")
            .to(List.of("receiver@example.com"))
            .subject("Hello")
            .cc(List.of("cc@example.com"))
            .bcc(List.of("bcc@example.com"))
            .replyTo(List.of("support@example.com"))
            .html("<strong>HTML body</strong>")
            .text("Text body")
            .header("X-Entity-Ref-ID", "123")
            .attachment(new ResendAttachment("Y29udGVudA==", "note.txt", null, "text/plain", "note"))
            .attachment(new ResendAttachment(null, "remote.pdf", "https://example.com/remote.pdf", null, null))
            .tag("category", "welcome")
            .scheduledAt(Instant.parse("2026-10-01T10:15:30Z"))
            .topicId("topic")
            .build();

        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("from", "Sender <sender@example.com>");
        expected.put("to", List.of("receiver@example.com"));
        expected.put("subject", "Hello");
        expected.put("cc", List.of("cc@example.com"));
        expected.put("bcc", List.of("bcc@example.com"));
        expected.put("reply_to", List.of("support@example.com"));
        expected.put("html", "<strong>HTML body</strong>");
        expected.put("text", "Text body");
        expected.put("headers", Map.of("X-Entity-Ref-ID", "123"));
        expected.put("attachments", List.of(
            Map.of("content", "Y29udGVudA==", "filename", "note.txt", "content_type", "text/plain", "content_id", "note"),
            Map.of("filename", "remote.pdf", "path", "https://example.com/remote.pdf")
        ));
        expected.put("tags", List.of(Map.of("name", "category", "value", "welcome")));
        expected.put("scheduled_at", "2026-10-01T10:15:30Z");
        expected.put("topic_id", "topic");

        assertEquals(expected, ModelTestUtils.toMap(jsonMapper, request));
    }

    @Test
    void deserialization(JsonMapper jsonMapper) throws IOException {
        String json = """
            {
              "from": "Sender <sender@example.com>",
              "to": ["receiver@example.com"],
              "subject": "Hello",
              "cc": ["cc@example.com"],
              "bcc": ["bcc@example.com"],
              "reply_to": ["support@example.com"],
              "html": "<strong>HTML body</strong>",
              "text": "Text body",
              "headers": {"X-Entity-Ref-ID": "123"},
              "attachments": [{"filename": "remote.pdf", "path": "https://example.com/remote.pdf"}],
              "tags": [{"name": "category", "value": "welcome"}],
              "scheduled_at": "in 1 min",
              "topic_id": "topic",
              "template": {"id": "welcome", "variables": {"name": "Sergio"}}
            }
            """;

        ResendEmailRequest request = jsonMapper.readValue(json, ResendEmailRequest.class);

        assertEquals("Sender <sender@example.com>", request.from());
        assertEquals(List.of("receiver@example.com"), request.to());
        assertEquals("Hello", request.subject());
        assertEquals(List.of("cc@example.com"), request.cc());
        assertEquals(List.of("bcc@example.com"), request.bcc());
        assertEquals(List.of("support@example.com"), request.replyTo());
        assertEquals("<strong>HTML body</strong>", request.html());
        assertEquals("Text body", request.text());
        assertEquals(Map.of("X-Entity-Ref-ID", "123"), request.headers());
        assertEquals(List.of(new ResendAttachment(null, "remote.pdf", "https://example.com/remote.pdf", null, null)), request.attachments());
        assertEquals(List.of(new ResendTag("category", "welcome")), request.tags());
        assertEquals("in 1 min", request.scheduledAt());
        assertEquals("topic", request.topicId());
        assertEquals(new ResendTemplate("welcome", Map.of("name", "Sergio")), request.template());
    }

    @Test
    void missingFieldsAreDeserializedAsNull(JsonMapper jsonMapper) throws IOException {
        ResendEmailRequest request = jsonMapper.readValue("{\"from\":\"sender@example.com\"}", ResendEmailRequest.class);

        assertEquals("sender@example.com", request.from());
        assertNull(request.to());
        assertNull(request.subject());
        assertNull(request.cc());
        assertNull(request.bcc());
        assertNull(request.replyTo());
        assertNull(request.html());
        assertNull(request.text());
        assertNull(request.headers());
        assertNull(request.attachments());
        assertNull(request.tags());
        assertNull(request.scheduledAt());
        assertNull(request.topicId());
        assertNull(request.template());
    }

    @Test
    void nullScheduleClearsThePreviousOne() {
        Instant noon = Instant.parse("2026-10-01T12:00:00Z");

        assertEquals("2026-10-01T12:00:00Z", ResendEmailRequest.builder().scheduledAt(noon).build().scheduledAt());
        assertNull(ResendEmailRequest.builder().scheduledAt(noon).scheduledAt((Instant) null).build().scheduledAt());
        assertNull(ResendEmailRequest.builder().scheduledAt("in 1 min").scheduledAt((String) null).build().scheduledAt());
    }

    @Test
    void validRequest(Validator validator) {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .subject("Hello")
            .tag("category", "welcome")
            .template(new ResendTemplate("welcome", null))
            .build();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void validationCascadesToTagsAndTemplate(Validator validator) {
        ResendEmailRequest request = ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .tag("category", "")
            .template(new ResendTemplate("", null))
            .build();

        Set<ConstraintViolation<ResendEmailRequest>> violations = validator.validate(request);

        assertEquals(Set.of("tags[0].value", "template.id"), ModelTestUtils.propertyPaths(violations));
    }
}
