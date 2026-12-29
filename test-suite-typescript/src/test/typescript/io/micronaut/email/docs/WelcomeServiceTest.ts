import { Property } from "java:io.micronaut.context.annotation";
import { BodyType } from "java:io.micronaut.email";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MockEmailSender } from "./MockEmailSender";
import { WelcomeService } from "./WelcomeService";

@Property({ name: "mock.emailsender", value: "true" })
@Property({ name: "javamail.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class WelcomeServiceTest {
    @Inject private readonly welcomeService!: WelcomeService;

    @Inject private readonly emailSender!: MockEmailSender;

    @Test
    emailIsCorrectlyBuilt(): void {
        this.welcomeService.sendWelcomeEmail();

        Assertions.assertEquals(1, this.emailSender.emails.length);
        const email = this.emailSender.emails[0];
        Assertions.assertEquals("sender@example.com", email.getFrom()?.getEmail());
        Assertions.assertEquals("john@example.com", [...email.getTo() ?? []].map(to => to.getEmail()).join());
        Assertions.assertEquals("Micronaut test", email.getSubject());
        Assertions.assertEquals("Hello dear Micronaut user", email.getBody()?.get(BodyType.TEXT).get());
        Assertions.assertEquals("<html><body><strong>Hello</strong> dear Micronaut user.</body></html>", email.getBody()?.get(BodyType.HTML).get());
    }
}
