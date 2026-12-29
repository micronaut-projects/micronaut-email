package io.micronaut.email.docs

import io.micronaut.context.annotation.Requires
import io.micronaut.core.util.StringUtils
import io.micronaut.email.Email
import io.micronaut.email.TransactionalEmailSender
import jakarta.inject.Named
import jakarta.inject.Singleton
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull

import java.util.function.Consumer
import scala.collection.mutable.ListBuffer

@Requires(property = "mock.emailsender", value = StringUtils.TRUE)
@Named("mock")
@Singleton
class MockEmailSender[I] extends TransactionalEmailSender[I, Email]:

  val emails: ListBuffer[Email] = ListBuffer.empty
  val requests: ListBuffer[Consumer[I]] = ListBuffer.empty

  override def getName: String = "mock"

  override def send(@NotNull @Valid email: Email, @NotNull emailRequest: Consumer[I]): Email =
    emails += email
    requests += emailRequest
    email
