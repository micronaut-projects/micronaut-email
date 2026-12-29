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
class WelcomeServiceTest:

  @Inject
  var welcomeService: WelcomeService = uninitialized

  @Inject
  var emailSender: MockEmailSender[?] = uninitialized

  @Test
  def transactionalHtmlEmailIsCorrectlyBuilt(): Unit =
    welcomeService.sendWelcomeEmail()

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
    assertEquals("Micronaut test", email.getSubject)
    assertNotNull(email.getBody)
    assertEquals("Hello dear Micronaut user", email.getBody.get(BodyType.TEXT).get)
    assertEquals("<html><body><strong>Hello</strong> dear Micronaut user.</body></html>", email.getBody.get(BodyType.HTML).get)
