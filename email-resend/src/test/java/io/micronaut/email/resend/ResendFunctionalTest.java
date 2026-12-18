package io.micronaut.email.resend;

import io.micronaut.email.AsyncEmailSender;
import io.micronaut.email.Attachment;
import io.micronaut.email.Email;
import io.micronaut.email.EmailSender;
import io.micronaut.email.resend.model.ResendEmail;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendError;
import io.micronaut.email.mailpit.client.MailpitClient;
import io.micronaut.email.mailpit.client.model.MailpitAttachment;
import io.micronaut.email.mailpit.client.model.MailpitMessage;
import io.micronaut.email.mailpit.client.model.MailpitMessageSummary;
import io.micronaut.email.test.SpreadsheetUtils;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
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
 *     {@code RESEND_TO}. If set, the tests also verify the content of the email received by Mailpit. If not set, the tests
 *     check delivery and are then reported as skipped, because they could not check the content.
 *     Use {@code https://user:password@mailpit.example.com} if Mailpit uses basic authentication. Exception messages and test
 *     reports may then contain the credentials, so don't publish the reports of such a run.</li>
 * </ul>
 * <p>The test sends real emails and, with a full access key, reads the emails of the Resend team. Run it with a dedicated Resend
 * team or domain, never from builds of untrusted pull requests.</p>
 */
@EnabledIfEnvironmentVariable(named = "RESEND_API_KEY", matches = ".+")
@EnabledIfEnvironmentVariable(named = "RESEND_FROM", matches = ".+")
@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ResendFunctionalTest implements TestPropertyProvider {
    private static final String SENDER_EMAIL = System.getenv("RESEND_FROM");
    private static final String RECIPIENT_EMAIL = env("RESEND_TO", "delivered@resend.dev");
    private static final @Nullable String MAILPIT_URL = env("MAILPIT_URL", null);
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
    MailpitClient mailpitClient;

    @Override
    public Map<String, String> getProperties() {
        return MAILPIT_URL == null ? Map.of() : Map.of("micronaut.http.services.mailpit.url", MAILPIT_URL);
    }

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
        MailpitMessage message = assertReceivedByMailpit(subject);
        assertTrue(message.text() != null && message.text().contains("Hello world"), message.text());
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
        MailpitMessage message = assertReceivedByMailpit(subject);
        assertTrue(message.html() != null && message.html().contains("<strong>Hello</strong>"), message.html());
        assertTrue(message.text() != null && message.text().contains("Hello from Micronaut Email."), message.text());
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
        List<MailpitAttachment> attachments = assertReceivedByMailpit(subject).attachments();
        assertNotNull(attachments);
        assertEquals(1, attachments.size());
        assertEquals("monthlyreports.xlsx", attachments.get(0).fileName());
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
        ResendEmail email;
        try {
            email = eventually("Resend to deliver the email " + response.id(), () -> deliveredEmail(authorization, response.id()));
        } catch (RestrictedApiKeyException e) {
            LOG.warn("Skipping the delivery check of the email {}. The API key can only send emails. Use a Resend API key with full access to check delivery. Resend error: {}",
                response.id(), e.getMessage());
            return;
        }
        assertEquals(subject, email.subject());
        assertEquals(List.of(RECIPIENT_EMAIL), email.to());
    }

    /**
     * @return The email once Resend delivered it, or {@code null} to keep polling.
     */
    private @Nullable ResendEmail deliveredEmail(String authorization, String id) {
        ResendEmail email;
        try {
            // The Micronaut HTTP client returns null for 404 responses. Resend responds 404 until the email is retrievable.
            email = resendClient.retrieve(authorization, id);
        } catch (HttpClientResponseException e) {
            Optional<ResendError> error = e.getResponse().getBody(ResendError.class);
            if (error.map(ResendError::name).filter(RESTRICTED_API_KEY::equals).isPresent()) {
                throw new RestrictedApiKeyException(error.get().message());
            }
            return fail("Cannot retrieve the email " + id + " to check delivery. HTTP status: " + e.getStatus().getCode()
                + ", Resend error: " + error.map(ResendError::toString).orElse(e.getMessage()), e);
        }
        String lastEvent = email == null ? null : email.lastEvent();
        if (lastEvent != null && FAILED_EVENTS.contains(lastEvent)) {
            fail("Resend did not deliver the email " + id + ". Last event: " + lastEvent);
        }
        return lastEvent != null && DELIVERED_EVENTS.contains(lastEvent) ? email : null;
    }

    /**
     * Without {@code MAILPIT_URL}, it aborts the test, which JUnit reports as skipped, so that a run without Mailpit does
     * not look as if it had checked the content of the email.
     */
    private MailpitMessage assertReceivedByMailpit(String subject) {
        assumeTrue(MAILPIT_URL != null, "Set MAILPIT_URL to check the content of the email received by Mailpit");
        String query = "subject:\"" + subject + "\"";
        MailpitMessageSummary summary = eventually("Mailpit to receive the email " + subject, () -> {
            List<MailpitMessageSummary> messages = mailpitClient.search(query, null, null, null).messages();
            return messages == null || messages.isEmpty() ? null : messages.get(0);
        });
        MailpitMessage message = mailpitClient.getMessage(summary.id());
        assertEquals(subject, message.subject());
        mailpitClient.deleteSearch(query, null);
        return message;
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

    private static @Nullable String env(String name, @Nullable String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static final class RestrictedApiKeyException extends RuntimeException {
        RestrictedApiKeyException(@Nullable String message) {
            super(message, null, false, false);
        }
    }
}
