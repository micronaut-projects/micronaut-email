import { Property } from "java:io.micronaut.context.annotation";
import { FromConfiguration } from "java:io.micronaut.email.configuration";
import { MailpitClient } from "java:io.micronaut.email.mailpit.client";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { UUID } from "java:java.util";
import { Assertions, Assumptions, Test } from "java:org.junit.jupiter.api";
import { DockerClientFactory } from "java:org.testcontainers";
import { OrderService } from "./OrderService";

@Property({ name: "spec.name", value: "OrderServiceTest" })
@Property({ name: "micronaut.email.from.email", value: "info@micronaut.io" })
@MicronautTest({ startApplication: false, environments: ["mailpit"] })
export class OrderServiceTest {
    @Inject private readonly orderService!: OrderService;

    @Inject private readonly client!: MailpitClient;

    @Inject private readonly fromConfiguration!: FromConfiguration;

    @Test
    @ExecuteOn(TaskExecutors.BLOCKING)
    sendsTheOrderEmail(): void {
        Assumptions.assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker is not available");

        const recipient = "example@micronaut.io";
        const orderNumber = UUID.randomUUID().toString();
        const text = `We have received your order ${orderNumber}. You will receive your product soon.`;
        const html = `<html><body><p>${text}</p></body></html>`;

        this.orderService.sendOrderEmail(recipient, orderNumber);

        const message = this.client.getMessage("latest");

        Assertions.assertEquals(this.fromConfiguration.getFrom().getEmail(), message.from()?.address());
        Assertions.assertEquals(recipient, [...message.to() ?? []].map(to => to.address()).join());
        Assertions.assertEquals(`Order Number: ${orderNumber}`, message.subject());
        Assertions.assertEquals(text, message.text());
        Assertions.assertEquals(html, message.html());
    }
}
