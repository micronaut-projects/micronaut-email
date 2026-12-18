package io.micronaut.email.resend;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micronaut.context.annotation.Property;
import io.micronaut.email.Attachment;
import io.micronaut.email.BodyType;
import io.micronaut.email.Contact;
import io.micronaut.email.Email;
import io.micronaut.email.EmailException;
import io.micronaut.email.resend.model.ResendAttachment;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendTag;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Property(name = "resend.api-key", value = "re_xxx")
@MicronautTest(startApplication = false)
class ResendEmailComposerTest {
    private static final byte[] CONTENT = "attachment content".getBytes(StandardCharsets.UTF_8);

    @Test
    void emailIsMappedToResendEmailRequest(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from(new Contact("sender@example.com", "Sender"))
            .to(new Contact("receiver@example.com", "Receiver"))
            .to("other@example.com")
            .cc("cc@example.com")
            .bcc(new Contact("bcc@example.com", "Blind"))
            .replyTo("support@example.com")
            .replyTo(new Contact("sales@example.com", "Sales"))
            .subject("Hello")
            .body("<strong>HTML body</strong>", "Text body")
            .attachment(Attachment.builder()
                .filename("note.txt")
                .contentType("text/plain")
                .content(CONTENT)
                .build())
            .attachment(Attachment.builder()
                .filename("cat.jpg")
                .contentType("image/jpeg")
                .content(CONTENT)
                .id("cat")
                .disposition("inline")
                .build())
            .build();

        ResendEmailRequest.Builder builder = composer.compose(email);

        assertNull(builder.getIdempotencyKey());
        ResendEmailRequest request = builder.build();
        assertEquals("Sender <sender@example.com>", request.from());
        assertEquals(List.of("Receiver <receiver@example.com>", "other@example.com"), request.to());
        assertEquals(List.of("cc@example.com"), request.cc());
        assertEquals(List.of("Blind <bcc@example.com>"), request.bcc());
        assertEquals(List.of("support@example.com", "Sales <sales@example.com>"), request.replyTo());
        assertEquals("Hello", request.subject());
        assertEquals("<strong>HTML body</strong>", request.html());
        assertEquals("Text body", request.text());
        String base64 = Base64.getEncoder().encodeToString(CONTENT);
        assertEquals(List.of(
            new ResendAttachment(base64, "note.txt", null, "text/plain", null),
            new ResendAttachment(base64, "cat.jpg", null, "image/jpeg", "cat")
        ), request.attachments());
        assertNull(request.headers());
        assertNull(request.tags());
        assertNull(request.scheduledAt());
        assertNull(request.topicId());
        assertNull(request.template());
    }

    @Test
    void emailWithoutOptionalFields(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from("sender@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .body("Text body")
            .build();

        ResendEmailRequest request = composer.compose(email).build();

        assertEquals("sender@example.com", request.from());
        assertEquals(List.of("receiver@example.com"), request.to());
        assertEquals("Text body", request.text());
        assertNull(request.html());
        assertNull(request.cc());
        assertNull(request.bcc());
        assertNull(request.replyTo());
        assertNull(request.attachments());
    }

    @Test
    void consumerCustomizesTheRequest(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from("sender@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .body("Text body")
            .build();

        ResendEmailRequest.Builder builder = composer.compose(email, request -> request
            .tag("category", "welcome")
            .header("X-Entity-Ref-ID", "123")
            .scheduledAt("in 1 min")
            .topicId("topic")
            .addCc("cc@example.com")
            .idempotencyKey("welcome/123"));

        assertNotNull(builder);
        assertEquals("welcome/123", builder.getIdempotencyKey());
        ResendEmailRequest request = builder.build();
        assertEquals(List.of(new ResendTag("category", "welcome")), request.tags());
        assertEquals(Map.of("X-Entity-Ref-ID", "123"), request.headers());
        assertEquals("in 1 min", request.scheduledAt());
        assertEquals("topic", request.topicId());
        assertEquals(List.of("cc@example.com"), request.cc());
        assertEquals(List.of("receiver@example.com"), request.to());
    }

    @Test
    void displayNamesWithSpecialCharactersAreQuoted(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from(new Contact("sender@example.com", "Acme, Inc."))
            .to(new Contact("john@example.com", "Doe, John"))
            .to(new Contact("quote@example.com", "Say \"Hi\""))
            .to(new Contact("backslash@example.com", "Back\\slash (IT)"))
            .to(new Contact("jane@example.com", "Jane O'Neil-Smith"))
            .to(new Contact("jose@example.com", "José Núñez"))
            .subject("Hello")
            .body("Text body")
            .build();

        ResendEmailRequest request = composer.compose(email).build();

        assertEquals("\"Acme, Inc.\" <sender@example.com>", request.from());
        assertEquals(List.of(
            "\"Doe, John\" <john@example.com>",
            "\"Say \\\"Hi\\\"\" <quote@example.com>",
            "\"Back\\\\slash (IT)\" <backslash@example.com>",
            "Jane O'Neil-Smith <jane@example.com>",
            "José Núñez <jose@example.com>"
        ), request.to());
    }

    @Test
    void displayNameWithASpecialCharacterIsQuoted(ResendEmailComposer composer) {
        assertAll(Stream.of("Doe, John", "A (B)", "A <B>", "A [B]", "A: B", "A; B", "A @ B", "Dr. Who", "Back\\slash")
            .map(name -> () -> assertEquals('"' + name.replace("\\", "\\\\") + "\" <john@example.com>", recipient(composer, name), name)));
    }

    @Test
    void displayNameWithoutSpecialCharactersIsNotQuoted(ResendEmailComposer composer) {
        assertAll(Stream.of("John", "John Doe", "O'Neil-Smith", "José Núñez", "a!#$%&*+/=?^_`{|}~")
            .map(name -> () -> assertEquals(name + " <john@example.com>", recipient(composer, name), name)));
    }

    private static String recipient(ResendEmailComposer composer, String name) {
        List<String> to = composer.compose(emailTo(new Contact("john@example.com", name))).build().to();
        assertNotNull(to);
        return to.get(0);
    }

    @Test
    void emptyDisplayNameSendsTheAddressOnly(ResendEmailComposer composer) {
        assertEquals(List.of("john@example.com"), composer.compose(emailTo(new Contact("john@example.com", ""))).build().to());
    }

    @Test
    void htmlOnlyBody(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from("sender@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .body("<strong>HTML body</strong>", BodyType.HTML)
            .build();

        ResendEmailRequest request = composer.compose(email).build();

        assertEquals("<strong>HTML body</strong>", request.html());
        assertNull(request.text());
    }

    /**
     * {@link Email} requires a body, but it does not enforce it without Micronaut Validation.
     */
    @Test
    void emailWithoutBody(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from("sender@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .build();

        ResendEmailRequest request = composer.compose(email).build();

        assertNull(request.html());
        assertNull(request.text());
    }

    @Test
    void addressThatWouldChangeTheRecipientsIsRejected(ResendEmailComposer composer) {
        assertAll(Stream.of("v@example.com>, <attacker@example.com", "v@example.com,attacker@example.com", "v@example.com;a@example.com",
                "v@example.com\r\nBcc: attacker@example.com", "v @example.com", "\"v\"@example.com", "v@example.com\u007f", "")
            .map(address -> () -> {
                EmailException e = assertThrows(EmailException.class, () -> composer.compose(emailTo(new Contact(address, "Name"))), address);
                assertEquals("A Resend sender or recipient email address is empty, or contains whitespace, a control character or one of <>,;\"",
                    e.getMessage());
            }));
    }

    @Test
    void senderAddressIsValidated(ResendEmailComposer composer) {
        Email email = Email.builder()
            .from("sender@example.com>, <attacker@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .body("Text body")
            .build();

        assertThrows(EmailException.class, () -> composer.compose(email));
    }

    @Test
    void nameWithAControlCharacterIsRejected(ResendEmailComposer composer) {
        assertAll(Stream.of("Evil\r\nBcc: attacker@example.com", "Tab\tName", "Null\u0000")
            .map(name -> () -> {
                EmailException e = assertThrows(EmailException.class, () -> composer.compose(emailTo(new Contact("john@example.com", name))));
                assertEquals("A Resend sender or recipient name contains a control character", e.getMessage());
            }));
    }

    private static Email emailTo(Contact to) {
        return Email.builder()
            .from("sender@example.com")
            .to(to)
            .subject("Hello")
            .body("Text body")
            .build();
    }

    @Test
    void inlineAttachmentWithoutIdLogsAWarning(ResendEmailComposer composer) {
        Logger logger = (Logger) LoggerFactory.getLogger(ResendEmailComposer.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            composer.compose(Email.builder()
                .from("sender@example.com")
                .to("receiver@example.com")
                .subject("Hello")
                .body("Text body")
                .attachment(attachment("inline.jpg", null, "inline"))
                .attachment(attachment("with-id.jpg", "cat", "inline"))
                .attachment(attachment("attached.jpg", null, null))
                .attachment(attachment("forged\nWARN line.jpg", null, "inline"))
                .build());
        } finally {
            logger.detachAppender(appender);
        }

        String advice = " has disposition 'inline' but no id, so Resend sends it as a regular attachment. "
            + "Set an id, for example with Attachment.builder().id(\"logo\"), and reference it as cid:logo in the HTML body.";
        assertEquals(List.of("Attachment inline.jpg" + advice, "Attachment forged WARN line.jpg" + advice),
            appender.list.stream()
                .filter(event -> event.getLevel() == Level.WARN)
                .map(ILoggingEvent::getFormattedMessage)
                .toList());
    }

    private static Attachment attachment(String filename, String id, String disposition) {
        return Attachment.builder()
            .filename(filename)
            .contentType("image/jpeg")
            .content(CONTENT)
            .id(id)
            .disposition(disposition)
            .build();
    }
}
