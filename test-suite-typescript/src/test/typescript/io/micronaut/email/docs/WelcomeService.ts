import { Email, EmailSender, MultipartBody } from "java:io.micronaut.email";
import { Singleton } from "java:jakarta.inject";

@Singleton
export class WelcomeService {

    constructor(private readonly emailSender: EmailSender<unknown, unknown>) {
    }

    sendWelcomeEmail(): void {
        this.emailSender.send(Email.builder()
            .from("sender@example.com")
            .to("john@example.com")
            .subject("Micronaut test")
            .body(new MultipartBody("<html><body><strong>Hello</strong> dear Micronaut user.</body></html>", "Hello dear Micronaut user")));
    }
}
