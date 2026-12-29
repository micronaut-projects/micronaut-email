import { Email, EmailSender, MultipartBody } from "java:io.micronaut.email";
import { Singleton } from "java:jakarta.inject";
import { Message } from "java:jakarta.mail";

/**
 * An example of customization for JavaMail messages
 */
@Singleton
export class CustomizedJavaMailService {

    constructor(private readonly emailSender: EmailSender<Message, unknown>) {
    }

    sendCustomizedEmail(): void {
        const email = Email.builder()
            .from("sender@example.com")
            .to("john@example.com")
            .subject("Micronaut test")
            .body(new MultipartBody(
                "<html><body><strong>Hello</strong> dear Micronaut user.</body></html>",
                "Hello dear Micronaut user"));

        // Customize the message with a header prior to sending
        this.emailSender.send(email, message => {
            try {
                message.addHeader("List-Unsubscribe", "<mailto:list@host.com?subject=unsubscribe>");
            } catch (e) {
                console.error("Failed to add header", e);
            }
        });
    }
}
