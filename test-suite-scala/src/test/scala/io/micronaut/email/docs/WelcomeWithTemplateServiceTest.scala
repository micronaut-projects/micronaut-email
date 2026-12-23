package io.micronaut.email.docs

import io.micronaut.context.annotation.Property
import io.micronaut.core.util.StringUtils
import io.micronaut.email.BodyType
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

@Property(name = "mock.emailsender", value = StringUtils.TRUE)
@Property(name = "javamail.enabled", value = StringUtils.FALSE)
@MicronautTest(startApplication = false)
class WelcomeWithTemplateServiceTest:

  @Inject
  var welcomeService: WelcomeWithTemplateService = uninitialized

  @Inject
  var emailSender: MockEmailSender[?] = uninitialized

  @Test
  def transactionalEmailIsCorrectlyBuilt(): Unit =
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

    val message = "Hello dear Micronaut user"
    val copyright = "© 2021 MICRONAUT FOUNDATION. ALL RIGHTS RESERVED"
    val address = "12140 Woodcrest Executive Dr., Ste 300 St. Louis, MO 63141"

    val text = email.getBody.get(BodyType.TEXT).get
    assertTrue(text.contains(message))
    assertTrue(text.contains(copyright))
    assertTrue(text.contains(address))

    val html = email.getBody.get(BodyType.HTML).get
    assertTrue(html.contains(s"""<h2 class="cit">$message</h2>"""))
    assertTrue(html.contains(s"<div>$copyright</div>"))
    assertTrue(html.contains(s"<div>$address</div>"))
