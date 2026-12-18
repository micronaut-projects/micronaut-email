package io.micronaut.email.resend;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.context.annotation.Requires;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.serde.annotation.Serdeable;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Test client for the Mailpit API. Mailpit must be reachable from the internet, and receive the emails of the recipient domain,
 * because Resend delivers the emails. The environment variable {@code MAILPIT_URL} populates the property {@code mailpit.url}.
 * Use {@code https://user:password@mailpit.example.com} if Mailpit uses basic authentication.
 * @see <a href="https://mailpit.axllent.org/docs/api-v1/">Mailpit API</a>
 */
@Requires(property = MailpitClient.PROPERTY_URL)
@Client("${" + MailpitClient.PROPERTY_URL + "}")
interface MailpitClient {
    String PROPERTY_URL = "mailpit.url";

    @Get("/api/v1/search{?query}")
    MessagesSummary search(@QueryValue String query);

    @Get("/api/v1/message/{id}")
    Message message(String id);

    @Delete("/api/v1/search{?query}")
    void delete(@QueryValue String query);

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MessagesSummary(@JsonProperty("messages") List<MessageSummary> messages) {
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MessageSummary(@JsonProperty("ID") String id,
                          @JsonProperty("Subject") @Nullable String subject) {
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(@JsonProperty("ID") String id,
                   @JsonProperty("Subject") @Nullable String subject,
                   @JsonProperty("Text") @Nullable String text,
                   @JsonProperty("HTML") @Nullable String html,
                   @JsonProperty("Attachments") @Nullable List<MessageAttachment> attachments) {
    }

    @Serdeable
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MessageAttachment(@JsonProperty("FileName") @Nullable String fileName,
                             @JsonProperty("ContentType") @Nullable String contentType) {
    }
}
