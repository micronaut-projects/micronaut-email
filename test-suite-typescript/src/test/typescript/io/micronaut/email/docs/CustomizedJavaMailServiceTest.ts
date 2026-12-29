import { Property } from "java:io.micronaut.context.annotation";
import { BodyType } from "java:io.micronaut.email";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Session } from "java:jakarta.mail";
import { MimeMessage } from "java:jakarta.mail.internet";
import { Properties } from "java:java.util";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MockEmailSender } from "./MockEmailSender";
import { CustomizedJavaMailService } from "./CustomizedJavaMailService";

@Property({ name: "mock.emailsender", value: "true" })
@Property({ name: "javamail.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class CustomizedJavaMailServiceTest {
    @Inject private readonly customizedJavaMailService!: CustomizedJavaMailService;

    @Inject private readonly emailSender!: MockEmailSender;

    @Test
    emailIsCustomized(): void {
        this.customizedJavaMailService.sendCustomizedEmail();

        Assertions.assertEquals(1, this.emailSender.emails.length);
        const email = this.emailSender.emails[0];
        Assertions.assertEquals("sender@example.com", email.getFrom()?.getEmail());
        Assertions.assertEquals("john@example.com", [...email.getTo() ?? []].map(to => to.getEmail()).join());
        Assertions.assertEquals("Micronaut test", email.getSubject());
        Assertions.assertEquals("Hello dear Micronaut user", email.getBody()?.get(BodyType.TEXT).get());
        Assertions.assertEquals("<html><body><strong>Hello</strong> dear Micronaut user.</body></html>", email.getBody()?.get(BodyType.HTML).get());
        const message = new MimeMessage(Session.getInstance(new Properties()));
        this.emailSender.requests[0](message);
        Assertions.assertEquals("<mailto:list@host.com?subject=unsubscribe>", message.getHeader("List-Unsubscribe").join());
    }
}
