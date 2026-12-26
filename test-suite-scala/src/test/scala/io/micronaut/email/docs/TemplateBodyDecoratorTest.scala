package io.micronaut.email.docs

import io.micronaut.context.BeanContext
import io.micronaut.email.template.TemplateBodyDecorator
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

@MicronautTest(startApplication = false)
class TemplateBodyDecoratorTest:

  @Inject
  var beanContext: BeanContext = uninitialized

  @Test
  def beanOfTypeTemplateBodyDecoratorExists(): Unit =
    assertTrue(beanContext.containsBean(classOf[TemplateBodyDecorator]))
