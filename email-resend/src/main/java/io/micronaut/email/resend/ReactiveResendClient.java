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

import io.micronaut.core.async.annotation.SingleResult;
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
import org.reactivestreams.Publisher;

/**
 * Non-blocking declarative HTTP client for the Resend API.
 * The {@code authorization} parameters expect the value {@code Bearer <API key>}.
 * @see <a href="https://resend.com/docs/api-reference/emails/send-email">Send Email</a>
 * @see <a href="https://resend.com/docs/api-reference/emails/retrieve-email">Retrieve Email</a>
 * @since 3.3.0
 */
@Client(id = ResendClient.SERVICE_ID, errorType = ResendError.class)
@Header(name = HttpHeaders.USER_AGENT, value = ResendClient.USER_AGENT)
public interface ReactiveResendClient {

    /**
     * Sends an email without blocking.
     *
     * @param authorization Authorization HTTP header value: {@code Bearer <API key>}
     * @param idempotencyKey Idempotency key
     * @param request Send email request
     * @return Send email response
     */
    @Post("/emails")
    @SingleResult
    Publisher<ResendEmailResponse> sendAsync(@Header(HttpHeaders.AUTHORIZATION) String authorization,
                                             @Nullable @Header(ResendClient.HEADER_IDEMPOTENCY_KEY) String idempotencyKey,
                                             @Body ResendEmailRequest request);

    /**
     * Retrieves a single email without blocking. It requires an API key with full access.
     *
     * @param authorization Authorization HTTP header value: {@code Bearer <API key>}
     * @param id Email ID
     * @return A publisher which emits the email. It signals an {@link io.micronaut.http.client.exceptions.HttpClientResponseException} if Resend responds with an error, including HTTP status 404 if the email does not exist
     */
    @Get("/emails/{id}")
    @SingleResult
    Publisher<ResendEmail> retrieve(@Header(HttpHeaders.AUTHORIZATION) String authorization,
                                    @PathVariable String id);
}
