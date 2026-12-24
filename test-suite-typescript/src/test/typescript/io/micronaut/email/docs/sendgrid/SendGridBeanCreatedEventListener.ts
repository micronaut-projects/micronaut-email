import { SendGrid } from "java:com.sendgrid";
import { Requires } from "java:io.micronaut.context.annotation";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

@Requires({ property: "spec.name", value: "SendGridBeanCreatedEventListenerTest" })
// tag::clazz[]
@Singleton
export class SendGridBeanCreatedEventListener implements BeanCreatedEventListener<SendGrid> {

    onCreated(event: BeanCreatedEvent<SendGrid>): SendGrid {
        const sendGrid = event.getBean();
        sendGrid.setRateLimitSleep(5000);
        return sendGrid;
    }
}
// end::clazz[]
