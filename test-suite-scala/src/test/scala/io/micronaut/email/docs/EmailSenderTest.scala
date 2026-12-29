package io.micronaut.email.docs

import io.micronaut.context.BeanContext
import io.micronaut.email.EmailSender
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

@MicronautTest(startApplication = false)
class EmailSenderTest:

  @Inject
  var beanContext: BeanContext = uninitialized

  @Test
  def beanOfTypeEmailSenderExists(): Unit =
    assertTrue(beanContext.containsBean(classOf[EmailSender[?, ?]]))
