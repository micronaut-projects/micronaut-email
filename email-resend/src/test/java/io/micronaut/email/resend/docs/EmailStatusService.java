package io.micronaut.email.resend.docs;

import io.micronaut.email.resend.ResendClient;
import io.micronaut.email.resend.ResendConfiguration;
import io.micronaut.email.resend.model.ResendEmail;
import io.micronaut.http.HttpHeaderValues;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

//tag::clazz[]
@Singleton
public class EmailStatusService {

    private final ResendClient resendClient;
    private final ResendConfiguration resendConfiguration;

    public EmailStatusService(ResendClient resendClient, ResendConfiguration resendConfiguration) {
        this.resendClient = resendClient;
        this.resendConfiguration = resendConfiguration;
    }

    public @Nullable String lastEvent(String emailId) {
        String authorization = HttpHeaderValues.AUTHORIZATION_PREFIX_BEARER + " " + resendConfiguration.getApiKey();
        ResendEmail email = resendClient.retrieve(authorization, emailId);
        return email == null ? null : email.lastEvent(); // <1>
    }
}
//end::clazz[]
