/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.email.resend;

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.annotation.Blocking;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.async.annotation.SingleResult;
import io.micronaut.core.util.StringUtils;
import io.micronaut.email.AsyncTransactionalEmailSender;
import io.micronaut.email.Email;
import io.micronaut.email.EmailException;
import io.micronaut.email.TransactionalEmailSender;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendError;
import io.micronaut.http.HttpHeaderValues;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.exceptions.HttpClientException;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * <a href="https://resend.com">Resend</a> implementation of {@link TransactionalEmailSender} and {@link AsyncTransactionalEmailSender}.
 */
@Requires(beans = ResendConfiguration.class)
@Named(ResendEmailSender.NAME)
@Singleton
@Internal
class ResendEmailSender implements TransactionalEmailSender<ResendEmailRequest.Builder, ResendEmailResponse>,
    AsyncTransactionalEmailSender<ResendEmailRequest.Builder, ResendEmailResponse> {
    /**
     * {@link ResendEmailSender} name.
     */
    @SuppressWarnings("WeakerAccess")
    public static final String NAME = "resend";

    private static final Logger LOG = LoggerFactory.getLogger(ResendEmailSender.class);
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 256;
    private static final String INVALID_IDEMPOTENCY_KEY = "A Resend idempotency key must have 1 to 256 printable ASCII characters, without spaces";
    private static final String MISSING_ID = "Resend responded without an email ID (check that micronaut.http.services.resend.url points to the Resend API)";
    private static final String NOT_FOUND_HINT = " (check that micronaut.http.services.resend.url points to the Resend API)";
    private static final String DID_NOT_RECEIVE_AN_EMAIL_RESPONSE = "Did not receive an email response";

    private final ResendClient resendClient;
    private final ReactiveResendClient asyncResendClient;
    private final ResendEmailComposer composer;
    private final String authorization;

    ResendEmailSender(ResendConfiguration configuration,
                      ResendClient resendClient,
                      ReactiveResendClient asyncResendClient,
                      ResendEmailComposer composer) {
        this.resendClient = resendClient;
        this.asyncResendClient = asyncResendClient;
        this.composer = composer;
        this.authorization = HttpHeaderValues.AUTHORIZATION_PREFIX_BEARER + " " + configuration.getApiKey();
    }

    @Override
    public String getName() {
        return NAME;
    }

    /**
     * Sends the email with the blocking {@link ResendClient}. Any HTTP client failure, including a connection error,
     * is thrown as an {@link EmailException}. The blocking client returns {@code null} for HTTP 404 responses, which this
     * method reports as an {@link EmailException} without the status.
     * Don't call it in a Netty event loop thread; use {@link #sendAsync(Email, Consumer)} instead.
     */
    @Blocking
    @Override
    public ResendEmailResponse send(Email email, Consumer<ResendEmailRequest.Builder> emailRequest) throws EmailException {
        ResendEmailRequest.Builder builder = compose(email, emailRequest);
        String idempotencyKey = validIdempotencyKey(builder.getIdempotencyKey());
        try {
            ResendEmailResponse response = resendClient.send(authorization, idempotencyKey, builder.build());
            traceEmailResponse(response);
            return response;
        } catch (HttpClientException e) {
            throw emailException(e);
        }
    }

    @Override
    @SingleResult
    public Publisher<ResendEmailResponse> sendAsync(Email email, Consumer<ResendEmailRequest.Builder> emailRequest) throws EmailException {
        return Mono.defer(() -> {
                ResendEmailRequest.Builder builder = compose(email, emailRequest);
                String idempotencyKey = validIdempotencyKey(builder.getIdempotencyKey());
                return Mono.from(asyncResendClient.sendAsync(authorization, idempotencyKey, builder.build()));
            })
            .onErrorMap(HttpClientException.class, ResendEmailSender::emailException)
            .handle((response, sink) -> {
                try {
                    traceEmailResponse(response);
                    sink.next(response);
                } catch (EmailException e) {
                    sink.error(e);
                }
            });
    }

    /**
     * Resend accepts idempotency keys of up to 256 characters. The key travels as an HTTP header, which cannot carry
     * other characters than printable ASCII without loss.
     */
    private static @Nullable String validIdempotencyKey(@Nullable String idempotencyKey) {
        if (idempotencyKey != null && (idempotencyKey.isEmpty()
            || idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH
            || idempotencyKey.chars().anyMatch(c -> c < '!' || c > '~'))) {
            throw new EmailException(INVALID_IDEMPOTENCY_KEY);
        }
        return idempotencyKey;
    }

    private ResendEmailRequest.Builder compose(Email email, Consumer<ResendEmailRequest.Builder> emailRequest) {
        if (LOG.isTraceEnabled()) {
            LOG.trace("Sending an email to {} recipients", recipients(email));
        }
        return composer.compose(email, emailRequest);
    }

    private static int recipients(Email email) {
        return size(email.getTo()) + size(email.getCc()) + size(email.getBcc());
    }

    private static int size(@Nullable Collection<?> collection) {
        return collection == null ? 0 : collection.size();
    }

    private static EmailException emailException(HttpClientException e) {
        if (e instanceof HttpClientResponseException responseException) {
            int statusCode = responseException.code();
            ResendError error = responseException.getResponse().getBody(ResendError.class).orElse(null);
            return new ResendEmailException(message(statusCode, error, responseException), statusCode, error, e);
        }
        return new EmailException(e);
    }

    private static String message(int statusCode, @Nullable ResendError error, HttpClientResponseException e) {
        StringBuilder sb = new StringBuilder("Resend responded with HTTP ").append(statusCode);
        if (error == null) {
            // Without a Resend error, explain why the request failed, for example a 200 response without a body
            sb.append(": ").append(ResendStrings.sanitize(e.getMessage()));
            if (statusCode == HttpStatus.NOT_FOUND.getCode()) {
                sb.append(NOT_FOUND_HINT);
            }
            return sb.toString();
        }
        if (error.name() != null) {
            sb.append(" (").append(ResendStrings.sanitize(error.name())).append(')');
        }
        if (error.message() != null) {
            sb.append(": ").append(ResendStrings.sanitize(error.message()));
        }
        return sb.toString();
    }

    private static void traceEmailResponse(@Nullable ResendEmailResponse response) {
        if (response == null) {
            throw new EmailException(DID_NOT_RECEIVE_AN_EMAIL_RESPONSE);
        }
        // Another server than Resend, for example a proxy, may respond with a success status and another JSON body
        if (!StringUtils.hasText(response.id())) {
            throw new EmailException(MISSING_ID);
        }
        if (LOG.isTraceEnabled()) {
            LOG.trace("Email ID: {}", response.id());
        }
    }
}
