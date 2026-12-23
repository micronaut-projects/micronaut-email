package io.micronaut.email.docs.mailpit

import io.micronaut.context.annotation.Requires
import io.micronaut.email.Email
import io.micronaut.email.EmailSender
import jakarta.inject.Singleton
import jakarta.validation.constraints.NotBlank

@Requires(property = "spec.name", value = "OrderServiceTest")
@Singleton
class OrderService(emailSender: EmailSender[?, ?]):

  def sendOrderEmail(@jakarta.validation.constraints.Email recipient: String, @NotBlank orderNumber: String): Unit =
    val text = s"We have received your order $orderNumber. You will receive your product soon."
    val html = s"<html><body><p>$text</p></body></html>"
    emailSender.send(Email.builder()
      .to(recipient)
      .subject(s"Order Number: $orderNumber")
      .body(html, text))
