package io.micronaut.email.docs

import io.micronaut.context.annotation.Property
import io.micronaut.core.util.StringUtils
import io.micronaut.email.BodyType
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

@Property(name = "mock.emailsender", value = StringUtils.TRUE)
@Property(name = "javamail.enabled", value = StringUtils.FALSE)
@MicronautTest(startApplication = false)
class SendAttachmentServiceTest:

  @Inject
  var sendAttachmentService: SendAttachmentService = uninitialized

  @Inject
  var emailSender: MockEmailSender[?] = uninitialized

  @Test
  def transactionalTextEmailIsCorrectlyBuilt(): Unit =
    sendAttachmentService.sendReport()

    assertEquals(1, emailSender.emails.size)
    val email = emailSender.emails.head
    assertEquals("sender@example.com", email.getFrom.getEmail)
    assertNull(email.getFrom.getName)
    assertEquals(1, email.getTo.size)
    val to = email.getTo.iterator.next()
    assertEquals("john@example.com", to.getEmail)
    assertNull(to.getName)
    assertNull(email.getCc)
    assertNull(email.getBcc)
    assertEquals("Monthly reports", email.getSubject)
    assertNotNull(email.getBody)
    assertEquals("Attached Monthly reports", email.getBody.get(BodyType.TEXT).get)
    assertEquals("<html><body><strong>Attached Monthly reports</strong>.</body></html>", email.getBody.get(BodyType.HTML).get)
    assertNotNull(email.getAttachments)
    val attachment = email.getAttachments.get(0)
    assertEquals("reports.xlsx", attachment.getFilename)
    assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", attachment.getContentType)
    assertNotNull(attachment.getContent)
