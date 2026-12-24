import { Property } from "java:io.micronaut.context.annotation";
import { BodyType } from "java:io.micronaut.email";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MockEmailSender } from "./MockEmailSender";
import { WelcomeWithTemplateService } from "./WelcomeWithTemplateService";

@Property({ name: "mock.emailsender", value: "true" })
@Property({ name: "javamail.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class WelcomeWithTemplateServiceTest {
    @Inject private readonly welcomeService!: WelcomeWithTemplateService;

    @Inject private readonly emailSender!: MockEmailSender;

    @Test
    emailIsCorrectlyBuilt(): void {
        this.welcomeService.sendWelcomeEmail();

        Assertions.assertEquals(1, this.emailSender.emails.length);
        const email = this.emailSender.emails[0];
        Assertions.assertEquals("sender@example.com", email.getFrom()?.getEmail());
        Assertions.assertEquals("john@example.com", [...email.getTo() ?? []].map(to => to.getEmail()).join());
        Assertions.assertEquals("Micronaut test", email.getSubject());
        const message = "Hello dear Micronaut user";
        const copyright = "© 2021 MICRONAUT FOUNDATION. ALL RIGHTS RESERVED";
        const address = "12140 Woodcrest Executive Dr., Ste 300 St. Louis, MO 63141";
        const text = email.getBody()?.get(BodyType.TEXT).get() ?? "";
        [message, copyright, address].forEach(part => Assertions.assertTrue(text.includes(part), text));
        const html = email.getBody()?.get(BodyType.HTML).get() ?? "";
        [`<h2 class="cit">${message}</h2>`, `<div>${copyright}</div>`, `<div>${address}</div>`]
            .forEach(part => Assertions.assertTrue(html.includes(part), html));
    }
}
