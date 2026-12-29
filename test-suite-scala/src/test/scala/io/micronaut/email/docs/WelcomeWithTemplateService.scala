package io.micronaut.email.docs

import io.micronaut.email.BodyType
import io.micronaut.email.Email
import io.micronaut.email.EmailSender
import io.micronaut.email.MultipartBody
import io.micronaut.email.template.TemplateBody
import io.micronaut.views.ModelAndView
import jakarta.inject.Singleton

import scala.jdk.CollectionConverters.*

@Singleton
class WelcomeWithTemplateService(emailSender: EmailSender[?, ?]):

  def sendWelcomeEmail(): Unit =
    val model = Map(
      "message" -> "Hello dear Micronaut user",
      "copyright" -> "© 2021 MICRONAUT FOUNDATION. ALL RIGHTS RESERVED",
      "address" -> "12140 Woodcrest Executive Dr., Ste 300 St. Louis, MO 63141"
    ).asJava
    emailSender.send(Email.builder()
      .from("sender@example.com")
      .to("john@example.com")
      .subject("Micronaut test")
      .body(MultipartBody(
        TemplateBody(BodyType.HTML, ModelAndView("htmltemplate", model)),
        TemplateBody(BodyType.TEXT, ModelAndView("texttemplate", model))
      )))
