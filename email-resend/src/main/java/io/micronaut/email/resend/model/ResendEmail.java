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
package io.micronaut.email.resend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Response of the Resend retrieve email API.
 * @see <a href="https://resend.com/docs/api-reference/emails/retrieve-email">Retrieve Email</a>
 *
 * @param object Object type. For example, {@code email}.
 * @param id Email ID.
 * @param to Recipients.
 * @param from Sender email address.
 * @param createdAt Creation timestamp as returned by Resend.
 * @param subject Subject.
 * @param html HTML body.
 * @param text Text body.
 * @param cc Cc recipients.
 * @param bcc Bcc recipients.
 * @param replyTo Reply-To addresses.
 * @param lastEvent Last event of the email. For example, {@code sent}, {@code delivered}, {@code bounced} or {@code opened}.
 * @param scheduledAt When the email is scheduled to be sent.
 * @param tags Tags.
 * @since 3.3.0
 */
@Serdeable
@JsonIgnoreProperties(ignoreUnknown = true)
public record ResendEmail(
    @JsonProperty("object") @Nullable String object,
    @JsonProperty("id") @NotBlank String id,
    @JsonProperty("to") @Nullable List<@Nullable String> to,
    @JsonProperty("from") @Nullable String from,
    @JsonProperty("created_at") @Nullable String createdAt,
    @JsonProperty("subject") @Nullable String subject,
    @JsonProperty("html") @Nullable String html,
    @JsonProperty("text") @Nullable String text,
    @JsonProperty("cc") @Nullable List<@Nullable String> cc,
    @JsonProperty("bcc") @Nullable List<@Nullable String> bcc,
    @JsonProperty("reply_to") @Nullable List<@Nullable String> replyTo,
    @JsonProperty("last_event") @Nullable String lastEvent,
    @JsonProperty("scheduled_at") @Nullable String scheduledAt,
    @JsonProperty("tags") @Nullable List<@Valid ResendTag> tags
) {
}
