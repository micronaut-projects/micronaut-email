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

import io.micronaut.core.annotation.Blocking;
import io.micronaut.email.resend.model.ResendEmail;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendError;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.client.annotation.Client;
import org.jspecify.annotations.Nullable;

/**
 * Blocking declarative HTTP client for the Resend API. Don't use it in a Netty event loop thread; use {@link ReactiveResendClient} instead.
 * The {@code authorization} parameters expect the value {@code Bearer <API key>}.
 * @see <a href="https://resend.com/docs/api-reference/emails/send-email">Send Email</a>
 * @see <a href="https://resend.com/docs/api-reference/emails/retrieve-email">Retrieve Email</a>
 * @since 3.3.0
 */
@Blocking
@Client(id = ResendClient.SERVICE_ID, errorType = ResendError.class)
@Header(name = HttpHeaders.USER_AGENT, value = ResendClient.USER_AGENT)
public interface ResendClient {
    /**
     * HTTP Client service ID.
     */
    String SERVICE_ID = "resend";

    /**
     * Resend API URL.
     */
    String DEFAULT_URL = "https://api.resend.com";

    /**
     * Resend rejects requests without a User-Agent HTTP header.
     */
    String USER_AGENT = "micronaut-email-resend";

    /**
     * Idempotency key HTTP header name.
     */
    String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";

    /**
     * Sends an email. To send emails, prefer {@link io.micronaut.email.EmailSender}, which builds the authorization
     * header and throws a {@link ResendEmailException} with Resend's error.
     *
     * @param authorization Authorization HTTP header value: {@code Bearer <API key>}
     * @param idempotencyKey Idempotency key
     * @param request Send email request
     * @return Send email response, or {@code null} if the server responds with HTTP status 404, which usually means
     * {@code micronaut.http.services.resend.url} does not point to the Resend API
     */
    @Post("/emails")
    @Nullable
    ResendEmailResponse send(@Header(HttpHeaders.AUTHORIZATION) String authorization,
                             @Nullable @Header(HEADER_IDEMPOTENCY_KEY) String idempotencyKey,
                             @Body ResendEmailRequest request);

    /**
     * Retrieves a single email. It requires an API key with full access.
     *
     * @param authorization Authorization HTTP header value: {@code Bearer <API key>}
     * @param id Email ID
     * @return The email, or {@code null} if Resend responds with HTTP status 404
     */
    @Get("/emails/{id}")
    @Nullable
    ResendEmail retrieve(@Header(HttpHeaders.AUTHORIZATION) String authorization,
                         @PathVariable String id);
}
