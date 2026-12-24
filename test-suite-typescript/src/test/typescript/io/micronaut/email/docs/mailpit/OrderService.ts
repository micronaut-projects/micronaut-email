import { Requires } from "java:io.micronaut.context.annotation";
import { Email, EmailSender } from "java:io.micronaut.email";
import { Singleton } from "java:jakarta.inject";
import { Email as EmailAddress, NotBlank } from "java:jakarta.validation.constraints";

@Requires({ property: "spec.name", value: "OrderServiceTest" })
@Singleton
export class OrderService {

    constructor(private readonly emailSender: EmailSender<unknown, unknown>) {
    }

    sendOrderEmail(@EmailAddress recipient: string, @NotBlank orderNumber: string): void {
        const text = `We have received your order ${orderNumber}. You will receive your product soon.`;
        const html = `<html><body><p>${text}</p></body></html>`;
        this.emailSender.send(Email.builder()
            .to(recipient)
            .subject(`Order Number: ${orderNumber}`)
            .body(html, text));
    }
}
