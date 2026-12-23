package io.micronaut.email.docs

import io.micronaut.email.Attachment
import io.micronaut.email.Email
import io.micronaut.email.EmailSender
import io.micronaut.email.MultipartBody
import jakarta.inject.Singleton
import org.apache.poi.xssf.usermodel.XSSFWorkbook

import java.io.ByteArrayOutputStream
import scala.util.Using

@Singleton
class SendAttachmentService(emailSender: EmailSender[?, ?]):

  def sendReport(): Unit =
    emailSender.send(Email.builder()
      .from("sender@example.com")
      .to("john@example.com")
      .subject("Monthly reports")
      .body(MultipartBody(
        "<html><body><strong>Attached Monthly reports</strong>.</body></html>",
        "Attached Monthly reports"
      ))
      .attachment(Attachment.builder()
        .filename("reports.xlsx")
        .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        .content(excel())
        .build()))

  private def excel(): Array[Byte] =
    val out = ByteArrayOutputStream()
    Using.resource(XSSFWorkbook()): workbook =>
      workbook.createSheet("Reports")
      workbook.write(out)
    out.toByteArray
