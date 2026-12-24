import { Attachment, Email, EmailSender, MultipartBody } from "java:io.micronaut.email";
import { Singleton } from "java:jakarta.inject";
import { ByteArrayOutputStream } from "java:java.io";
import { XSSFWorkbook } from "java:org.apache.poi.xssf.usermodel";
import type { bytes } from "micronaut";

@Singleton
export class SendAttachmentService {

    constructor(private readonly emailSender: EmailSender<unknown, unknown>) {
    }

    sendReport(): void {
        this.emailSender.send(Email.builder()
            .from("sender@example.com")
            .to("john@example.com")
            .subject("Monthly reports")
            .body(new MultipartBody("<html><body><strong>Attached Monthly reports</strong>.</body></html>", "Attached Monthly reports"))
            .attachment(Attachment.builder()
                .filename("reports.xlsx")
                .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .content(excel())
                .build()));
    }
}

function excel(): bytes {
    const workbook = new XSSFWorkbook();
    workbook.createSheet("Reports");
    const output = new ByteArrayOutputStream();
    try {
        workbook.write(output);
    } finally {
        output.close();
    }
    return output.toByteArray();
}
