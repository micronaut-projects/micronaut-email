package io.micronaut.email.resend;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Requires;
import io.micronaut.email.resend.docs.EmailStatusService;
import io.micronaut.email.resend.model.ResendEmail;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendError;
import io.micronaut.email.resend.model.ResendTag;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import jakarta.inject.Inject;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ResendClientTest implements TestPropertyProvider {
    private static final String MOCK_SPEC_NAME = "ResendClientTest.ResendMock";
    private static final String AUTHORIZATION = "Bearer re_test";
    private static final String EMAIL_ID = "4ef9a417-02e9-4d39-ad75-9611e0fcc33c";
    private static final String UNKNOWN_ID = "unknown";
    private static final String RESTRICTED_ID = "restricted";

    private EmbeddedServer resend;

    @Inject
    ResendClient client;

    @Inject
    ReactiveResendClient reactiveClient;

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
    void send() {
        ResendEmailResponse response = client.send(AUTHORIZATION, null, request());

        assertNotNull(response);
        assertEquals(EMAIL_ID, response.id());
    }

    @Test
    void sendWithIdempotencyKey() {
        ResendEmailResponse response = client.send(AUTHORIZATION, "key-1", request());

        assertNotNull(response);
        assertEquals("key-1", response.id());
    }

    @Test
    void sendAsync() {
        ResendEmailResponse response = Mono.from(reactiveClient.sendAsync(AUTHORIZATION, null, request())).block();

        assertNotNull(response);
        assertEquals(EMAIL_ID, response.id());
    }

    @Test
    void sendAsyncWithIdempotencyKey() {
        ResendEmailResponse response = Mono.from(reactiveClient.sendAsync(AUTHORIZATION, "key-2", request())).block();

        assertNotNull(response);
        assertEquals("key-2", response.id());
    }

    @Test
    void retrieve() {
        assertExpectedEmail(client.retrieve(AUTHORIZATION, EMAIL_ID));
    }

    @Test
    void retrieveReactive() {
        assertExpectedEmail(Mono.from(reactiveClient.retrieve(AUTHORIZATION, EMAIL_ID)).block());
    }

    @Test
    void retrieveWithTheConfiguredApiKey(EmailStatusService emailStatusService) {
        assertEquals("delivered", emailStatusService.lastEvent(EMAIL_ID));
        assertNull(emailStatusService.lastEvent(UNKNOWN_ID));
    }

    @Test
    void retrieveUnknownEmailReturnsNull() {
        assertNull(client.retrieve(AUTHORIZATION, UNKNOWN_ID));
    }

    @Test
    void retrieveUnknownEmailReactiveErrorsWithNotFound() {
        Mono<ResendEmail> email = Mono.from(reactiveClient.retrieve(AUTHORIZATION, UNKNOWN_ID));

        HttpClientResponseException e = assertThrows(HttpClientResponseException.class, email::block);
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals("not_found", e.getResponse().getBody(ResendError.class).map(ResendError::name).orElse(null));
    }

    @Test
    void retrieveWithRestrictedApiKeyThrows() {
        HttpClientResponseException e = assertThrows(HttpClientResponseException.class,
            () -> client.retrieve(AUTHORIZATION, RESTRICTED_ID));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
        assertEquals("restricted_api_key", e.getResponse().getBody(ResendError.class).map(ResendError::name).orElse(null));
    }

    @Test
    void retrieveReactiveWithRestrictedApiKeyErrors() {
        Mono<ResendEmail> email = Mono.from(reactiveClient.retrieve(AUTHORIZATION, RESTRICTED_ID));

        HttpClientResponseException e = assertThrows(HttpClientResponseException.class, email::block);
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    private static ResendEmailRequest request() {
        return ResendEmailRequest.builder()
            .from("sender@example.com")
            .addTo("receiver@example.com")
            .subject("Hello")
            .text("Text body")
            .build();
    }

    private static void assertExpectedEmail(@Nullable ResendEmail email) {
        assertNotNull(email);
        assertEquals("email", email.object());
        assertEquals(EMAIL_ID, email.id());
        assertEquals(List.of("delivered@resend.dev"), email.to());
        assertEquals("Acme <onboarding@resend.dev>", email.from());
        assertEquals("2023-04-03T22:13:42.674981+00:00", email.createdAt());
        assertEquals("Hello World", email.subject());
        assertEquals("Congrats on sending your <strong>first email</strong>!", email.html());
        assertNull(email.text());
        assertEquals(Arrays.asList((String) null), email.cc());
        assertEquals(Arrays.asList((String) null), email.bcc());
        assertEquals(Arrays.asList((String) null), email.replyTo());
        assertEquals("delivered", email.lastEvent());
        assertNull(email.scheduledAt());
        assertEquals(List.of(new ResendTag("category", "confirm_email")), email.tags());
    }

    @Requires(property = "spec.name", value = MOCK_SPEC_NAME)
    @Controller("/emails")
    static class ResendMock {

        /**
         * Responds with the idempotency key as the email ID, if the request has one, to verify the client sends it.
         */
        @Post
        HttpResponse<?> send(@Header(HttpHeaders.AUTHORIZATION) String authorization,
                             @Header(HttpHeaders.USER_AGENT) String userAgent,
                             @Header(ResendClient.HEADER_IDEMPOTENCY_KEY) @Nullable String idempotencyKey,
                             @Body Map<String, Object> body) {
            if (!AUTHORIZATION.equals(authorization)
                || !ResendClient.USER_AGENT.equals(userAgent)
                || !"Hello".equals(body.get("subject"))) {
                return HttpResponse.badRequest();
            }
            return HttpResponse.ok(Map.of("id", idempotencyKey == null ? EMAIL_ID : idempotencyKey));
        }

        @Get("/{id}")
        HttpResponse<String> retrieve(HttpRequest<?> request, String id) {
            if (!AUTHORIZATION.equals(request.getHeaders().get(HttpHeaders.AUTHORIZATION))) {
                return HttpResponse.badRequest();
            }
            if (RESTRICTED_ID.equals(id)) {
                return HttpResponse.<String>status(HttpStatus.UNAUTHORIZED)
                    .body("{\"statusCode\":401,\"name\":\"restricted_api_key\",\"message\":\"This API key is restricted to only send emails\"}");
            }
            if (!EMAIL_ID.equals(id)) {
                return HttpResponse.notFound("{\"statusCode\":404,\"name\":\"not_found\",\"message\":\"Email not found\"}");
            }
            return HttpResponse.ok("""
                {
                  "object": "email",
                  "id": "4ef9a417-02e9-4d39-ad75-9611e0fcc33c",
                  "to": ["delivered@resend.dev"],
                  "from": "Acme <onboarding@resend.dev>",
                  "created_at": "2023-04-03T22:13:42.674981+00:00",
                  "subject": "Hello World",
                  "html": "Congrats on sending your <strong>first email</strong>!",
                  "text": null,
                  "bcc": [null],
                  "cc": [null],
                  "reply_to": [null],
                  "last_event": "delivered",
                  "scheduled_at": null,
                  "tags": [{"name": "category", "value": "confirm_email"}],
                  "unknown": true
                }
                """);
        }
    }
}
