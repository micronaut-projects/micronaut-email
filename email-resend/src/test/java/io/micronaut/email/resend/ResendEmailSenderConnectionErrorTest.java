package io.micronaut.email.resend;

import io.micronaut.context.ApplicationContext;
import io.micronaut.core.type.Argument;
import io.micronaut.email.AsyncEmailSender;
import io.micronaut.email.Email;
import io.micronaut.email.EmailException;
import io.micronaut.email.EmailSender;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.http.client.exceptions.HttpClientException;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ResendEmailSenderConnectionErrorTest {

    private ApplicationContext ctx;

    @BeforeAll
    void startContext() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        ctx = ApplicationContext.run(Map.of(
            "resend.api-key", "re_test",
            "micronaut.http.services.resend.url", "http://localhost:" + closedPort
        ));
    }

    @AfterAll
    void stopContext() {
        ctx.close();
    }

    @Test
    void connectionErrorIsThrownAsEmailException() {
        EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender = ctx.getBean(
            Argument.of(EmailSender.class, ResendEmailRequest.Builder.class, ResendEmailResponse.class));

        assertConnectionError(assertThrows(EmailException.class, () -> emailSender.send(email())));
    }

    @Test
    void connectionErrorIsEmittedAsEmailException() {
        AsyncEmailSender<ResendEmailRequest.Builder, ResendEmailResponse> asyncEmailSender = ctx.getBean(
            Argument.of(AsyncEmailSender.class, ResendEmailRequest.Builder.class, ResendEmailResponse.class));
        Mono<ResendEmailResponse> response = Mono.from(asyncEmailSender.sendAsync(email()));

        assertConnectionError(assertThrows(EmailException.class, response::block));
    }

    private static void assertConnectionError(EmailException e) {
        assertEquals(EmailException.class, e.getClass());
        HttpClientException cause = assertInstanceOf(HttpClientException.class, e.getCause());
        assertFalse(cause instanceof HttpClientResponseException);
    }

    private static Email.Builder email() {
        return Email.builder()
            .from("sender@example.com")
            .to("receiver@example.com")
            .subject("Hello")
            .body("Text body");
    }
}
