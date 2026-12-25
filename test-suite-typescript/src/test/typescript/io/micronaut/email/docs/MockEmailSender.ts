import { Requires } from "java:io.micronaut.context.annotation";
import { OneObject } from "java:io.micronaut.context.typescript";
import { Email, TransactionalEmailSender } from "java:io.micronaut.email";
import { Named, Singleton } from "java:jakarta.inject";

/** Keeps the emails instead of sending them. */
@Requires({ property: "mock.emailsender", value: "true" })
@Named("mock")
@OneObject
@Singleton
export class MockEmailSender implements TransactionalEmailSender.Required<unknown, Email> {
    readonly emails: Email[] = [];
    readonly requests: ((request: unknown) => void)[] = [];

    getName(): string {
        return "mock";
    }

    send(email: Email, emailRequest: (request: unknown) => void): Email {
        this.emails.push(email);
        this.requests.push(emailRequest);
        return email;
    }
}
