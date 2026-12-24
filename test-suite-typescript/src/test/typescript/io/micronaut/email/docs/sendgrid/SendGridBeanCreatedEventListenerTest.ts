import { SendGrid } from "java:com.sendgrid";
import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@Property({ name: "spec.name", value: "SendGridBeanCreatedEventListenerTest" })
@Property({ name: "sendgrid.api-key", value: "xxx" })
@Property({ name: "javamail.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class SendGridBeanCreatedEventListenerTest {
    @Inject private readonly sendGrid!: SendGrid;

    @Test
    sendGridBeanIsCustomizedByTheListener(): void {
        Assertions.assertEquals(5000, this.sendGrid.getRateLimitSleep());
    }
}
