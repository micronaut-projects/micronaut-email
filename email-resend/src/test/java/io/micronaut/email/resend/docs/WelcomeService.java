package io.micronaut.email.resend.docs;

import io.micronaut.email.Email;
import io.micronaut.email.EmailSender;
import io.micronaut.email.resend.model.ResendEmailRequest;
import io.micronaut.email.resend.model.ResendEmailResponse;
import io.micronaut.email.resend.model.ResendTemplate;
import jakarta.inject.Singleton;

import java.util.Map;

//tag::clazz[]
@Singleton
public class WelcomeService {

    private final EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender;

    public WelcomeService(EmailSender<ResendEmailRequest.Builder, ResendEmailResponse> emailSender) {
        this.emailSender = emailSender;
    }

    public String sendWelcome(String recipient, String name) {
        Email.Builder email = Email.builder()
            .from("welcome@example.com")
            .to(recipient)
            .subject("Welcome, " + name) // <1>
            .body("Placeholder"); // <2>

        ResendEmailResponse response = emailSender.send(email, request -> request
            .template(new ResendTemplate("welcome", Map.of("name", name)))
            .html(null) // <3>
            .text(null));
        return response.id();
    }
}
//end::clazz[]
