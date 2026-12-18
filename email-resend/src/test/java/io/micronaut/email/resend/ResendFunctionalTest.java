package io.micronaut.email.resend;

import io.micronaut.context.BeanProvider;
import io.micronaut.email.AsyncEmailSender;
import io.micronaut.email.Attachment;
import io.micronaut.email.Email;
import io.micronaut.email.EmailSender;
import io.micronaut.email.resend.model.ResendEmail;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendError;
import io.micronaut.email.test.SpreadsheetUtils;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Sends emails with a real Resend account and verifies they are delivered.
 *
 * <ul>
 *     <li>{@code RESEND_API_KEY} (required): Resend API key. It populates {@code resend.api-key}.
 *     With a full access key, the test also retrieves the email from Resend and waits until it is delivered.
 *     With a sending access key, the test skips that check and logs a warning.</li>
 *     <li>{@code RESEND_FROM} (required): sender address of a domain verified in Resend.</li>
 *     <li>{@code RESEND_TO} (optional): recipient. Defaults to the Resend test address {@code delivered@resend.dev}.</li>
 *     <li>{@code MAILPIT_URL} (optional): URL of a Mailpit instance, reachable from the internet, which receives the emails of
 *     {@code RESEND_TO}. If set, the test also verifies the email arrives at Mailpit.</li>
 * </ul>
 */
@EnabledIfEnvironmentVariable(named = "RESEND_API_KEY", matches = ".+")
@EnabledIfEnvironmentVariable(named = "RESEND_FROM", matches = ".+")
@MicronautTest(startApplication = false)
class ResendFunctionalTest {
    private static final String SENDER_EMAIL = System.getenv("RESEND_FROM");
    private static final String RECIPIENT_EMAIL = env("RESEND_TO", "delivered@resend.dev");
    private static final Set<String> DELIVERED_EVENTS = Set.of("delivered", "opened", "clicked");
    private static final Set<String> FAILED_EVENTS = Set.of("bounced", "complained", "failed", "canceled", "suppressed");
    private static final Duration TIMEOUT = Duration.ofMinutes(3);
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(3);
    private static final String RESTRICTED_API_KEY = "restricted_api_key";
    private static final Logger LOG = LoggerFactory.getLogger(ResendFunctionalTest.class);

    @Inject
    EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender;

    @Inject
    AsyncEmailSender<ResendEmailRequest.Builder, ResendEmailResponse> asyncEmailSender;

    @Inject
    ResendConfiguration resendConfiguration;

    @Inject
    ResendClient resendClient;

    @Inject
    BeanProvider<MailpitClient> mailpitClient;

    @Test
    void sendEmail() {
        String subject = subject("Test");

        ResendEmailResponse response = emailSender.send(Email.builder()
                .from(SENDER_EMAIL)
                .to(RECIPIENT_EMAIL)
                .subject(subject)
                .body("Hello world"),
            request -> request.tag("category", "functional-test"));

        assertDelivered(response, subject);
        assertReceivedByMailpit(subject).ifPresent(message ->
            assertTrue(message.text() != null && message.text().contains("Hello world"), message.text()));
    }

    @Test
    void sendEmailWithHtmlAndText() {
        String subject = subject("HTML Test");

        ResendEmailResponse response = emailSender.send(Email.builder()
            .from(SENDER_EMAIL)
            .to(RECIPIENT_EMAIL)
            .subject(subject)
            .body("<strong>Hello</strong> from Micronaut Email.", "Hello from Micronaut Email."));

        assertDelivered(response, subject);
        assertReceivedByMailpit(subject).ifPresent(message -> {
            assertTrue(message.html() != null && message.html().contains("<strong>Hello</strong>"), message.html());
            assertTrue(message.text() != null && message.text().contains("Hello from Micronaut Email."), message.text());
        });
    }

    @Test
    void sendEmailWithAttachment() throws IOException {
        String subject = subject("Attachment Test");

        ResendEmailResponse response = emailSender.send(Email.builder()
            .from(SENDER_EMAIL)
            .to(RECIPIENT_EMAIL)
            .subject(subject)
            .body("Hello world")
            .attachment(Attachment.builder()
                .filename("monthlyreports.xlsx")
                .contentType(MediaType.MICROSOFT_EXCEL_OPEN_XML)
                .content(SpreadsheetUtils.spreadsheet())
                .build()));

        assertDelivered(response, subject);
        assertReceivedByMailpit(subject).ifPresent(message -> {
            List<MailpitClient.MessageAttachment> attachments = message.attachments();
            assertNotNull(attachments);
            assertEquals(1, attachments.size());
            assertEquals("monthlyreports.xlsx", attachments.get(0).fileName());
        });
    }

    @Test
    void sendEmailAsync() {
        String subject = subject("Async Test");

        ResendEmailResponse response = Mono.from(asyncEmailSender.sendAsync(Email.builder()
                .from(SENDER_EMAIL)
                .to(RECIPIENT_EMAIL)
                .subject(subject)
                .body("Hello world")))
            .block(Duration.ofSeconds(30));

        assertNotNull(response);
        assertDelivered(response, subject);
        assertReceivedByMailpit(subject);
    }

    private void assertDelivered(ResendEmailResponse response, String subject) {
        assertNotNull(response.id());
        String authorization = "Bearer " + resendConfiguration.getApiKey();
        Optional<ResendEmail> email = eventually("Resend to deliver the email " + response.id(), () -> {
            Optional<ResendEmail> retrieved = retrieve(authorization, response.id());
            if (retrieved.isEmpty()) {
                return Optional.<ResendEmail>empty();
            }
            String lastEvent = retrieved.get().lastEvent();
            if (lastEvent != null && FAILED_EVENTS.contains(lastEvent)) {
                fail("Resend did not deliver the email " + response.id() + ". Last event: " + lastEvent);
            }
            return lastEvent != null && DELIVERED_EVENTS.contains(lastEvent) ? retrieved : null;
        });
        email.ifPresent(delivered -> {
            assertEquals(subject, delivered.subject());
            assertEquals(List.of(RECIPIENT_EMAIL), delivered.to());
        });
    }

    /**
     * @return The email, {@code null} if Resend does not know it yet, or empty if the API key cannot retrieve emails.
     */
    private @Nullable Optional<ResendEmail> retrieve(String authorization, String id) {
        try {
            // The Micronaut HTTP client returns null for 404 responses. Resend responds 404 until the email is retrievable.
            ResendEmail email = resendClient.retrieve(authorization, id);
            return email == null ? null : Optional.of(email);
        } catch (HttpClientResponseException e) {
            Optional<ResendError> error = e.getResponse().getBody(ResendError.class);
            if (error.map(ResendError::name).filter(RESTRICTED_API_KEY::equals).isPresent()) {
                LOG.warn("Skipping the delivery check of the email {}. The API key can only send emails. Use a Resend API key with full access to check delivery. Resend error: {}",
                    id, error.get().message());
                return Optional.empty();
            }
            return fail("Cannot retrieve the email " + id + " to check delivery. HTTP status: " + e.getStatus().getCode()
                + ", Resend error: " + error.map(ResendError::toString).orElse(e.getMessage()), e);
        }
    }

    private Optional<MailpitClient.Message> assertReceivedByMailpit(String subject) {
        if (!mailpitClient.isPresent()) {
            return Optional.empty();
        }
        MailpitClient mailpit = mailpitClient.get();
        String query = "subject:\"" + subject + "\"";
        MailpitClient.MessageSummary summary = eventually("Mailpit to receive the email " + subject, () -> {
            List<MailpitClient.MessageSummary> messages = mailpit.search(query).messages();
            return messages == null || messages.isEmpty() ? null : messages.get(0);
        });
        MailpitClient.Message message = mailpit.message(summary.id());
        assertEquals(subject, message.subject());
        mailpit.delete(query);
        return Optional.of(message);
    }

    private static <T> T eventually(String description, Supplier<T> supplier) {
        Instant deadline = Instant.now().plus(TIMEOUT);
        while (Instant.now().isBefore(deadline)) {
            T result = supplier.get();
            if (result != null) {
                return result;
            }
            try {
                Thread.sleep(POLL_INTERVAL.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Interrupted while waiting for " + description, e);
            }
        }
        return fail("Timed out after " + TIMEOUT + " waiting for " + description);
    }

    private static String subject(String name) {
        return "[Resend] " + name + " " + UUID.randomUUID();
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
