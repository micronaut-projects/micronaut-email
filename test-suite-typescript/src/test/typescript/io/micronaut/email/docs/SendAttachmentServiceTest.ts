import { Property } from "java:io.micronaut.context.annotation";
import { BodyType } from "java:io.micronaut.email";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MockEmailSender } from "./MockEmailSender";
import { SendAttachmentService } from "./SendAttachmentService";

@Property({ name: "mock.emailsender", value: "true" })
@Property({ name: "javamail.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class SendAttachmentServiceTest {
    @Inject private readonly sendAttachmentService!: SendAttachmentService;

    @Inject private readonly emailSender!: MockEmailSender;

    @Test
    emailIsCorrectlyBuilt(): void {
        this.sendAttachmentService.sendReport();

        Assertions.assertEquals(1, this.emailSender.emails.length);
        const email = this.emailSender.emails[0];
        Assertions.assertEquals("sender@example.com", email.getFrom()?.getEmail());
        Assertions.assertEquals("john@example.com", [...email.getTo() ?? []].map(to => to.getEmail()).join());
        Assertions.assertEquals("Monthly reports", email.getSubject());
        Assertions.assertEquals("Attached Monthly reports", email.getBody()?.get(BodyType.TEXT).get());
        Assertions.assertEquals("<html><body><strong>Attached Monthly reports</strong>.</body></html>", email.getBody()?.get(BodyType.HTML).get());
        const attachment = email.getAttachments()?.[0];
        Assertions.assertEquals("reports.xlsx", attachment?.getFilename());
        Assertions.assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", attachment?.getContentType());
        // a workbook is a ZIP file
        Assertions.assertEquals("PK", new TextDecoder().decode(new Uint8Array(attachment?.getContent() ?? []).subarray(0, 2)));
    }
}
