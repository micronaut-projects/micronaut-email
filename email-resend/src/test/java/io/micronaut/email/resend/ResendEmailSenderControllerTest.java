package io.micronaut.email.resend;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.core.annotation.NonBlocking;
import io.micronaut.email.Email;
import io.micronaut.email.EmailSender;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link EmailSender} blocks, as the guide says: it works from a blocking thread and fails on a Netty event loop thread.
 */
@Property(name = "spec.name", value = ResendEmailSenderControllerTest.APP_SPEC_NAME)
@MicronautTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ResendEmailSenderControllerTest implements TestPropertyProvider {
    static final String APP_SPEC_NAME = "ResendEmailSenderControllerTest.App";
    private static final String MOCK_SPEC_NAME = "ResendEmailSenderControllerTest.ResendMock";
    private static final String EMAIL_ID = "4ef9a417-02e9-4d39-ad75-9611e0fcc33c";

    private EmbeddedServer resend;

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Override
    public Map<String, String> getProperties() {
        resend = ApplicationContext.run(EmbeddedServer.class, Map.of("spec.name", MOCK_SPEC_NAME));
        return Map.of(
            "micronaut.http.services.resend.url", resend.getURL().toString(),
            "resend.api-key", "re_test"
        );
    }

    @AfterAll
    void stopResend() {
        if (resend != null) {
            resend.close();
        }
    }

    @Test
    void sendFromABlockingThread() {
        assertEquals(EMAIL_ID, httpClient.toBlocking().retrieve("/newsletter/blocking"));
    }

    @Test
    void sendFromAnEventLoopThreadFails() {
        HttpClientResponseException e = assertThrows(HttpClientResponseException.class,
            () -> httpClient.toBlocking().retrieve("/newsletter/event-loop"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, e.getStatus());
    }

    @Requires(property = "spec.name", value = APP_SPEC_NAME)
    @Controller("/newsletter")
    static class NewsletterController {
        private final EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender;

        NewsletterController(EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender) {
            this.emailSender = emailSender;
        }

        @ExecuteOn(TaskExecutors.BLOCKING)
        @Get("/blocking")
        String blocking() {
            return send();
        }

        @NonBlocking
        @Get("/event-loop")
        String eventLoop() {
            return send();
        }

        private String send() {
            return emailSender.send(Email.builder()
                .from("sender@example.com")
                .to("receiver@example.com")
                .subject("Hello")
                .body("Text body")).id();
        }
    }

    @Requires(property = "spec.name", value = MOCK_SPEC_NAME)
    @Controller("/emails")
    static class ResendMock {
        @Post
        HttpResponse<Map<String, String>> send() {
            return HttpResponse.ok(Map.of("id", EMAIL_ID));
        }
    }
}
