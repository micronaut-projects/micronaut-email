package io.micronaut.email.docs.mailpit

import io.micronaut.context.annotation.Property
import io.micronaut.email.configuration.FromConfiguration
import io.micronaut.email.mailpit.client.MailpitClient
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.utility.DockerImageName

import java.util
import java.util.UUID
import scala.jdk.CollectionConverters.*

@Property(name = "spec.name", value = "OrderServiceTest")
@Property(name = "micronaut.email.from.email", value = "info@micronaut.io")
@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrderServiceTest extends TestPropertyProvider:

  private val mailpit = MailpitContainer()

  override def getProperties: util.Map[String, String] =
    assumeTrue(DockerClientFactory.instance().isDockerAvailable)
    mailpit.start()
    util.Map.of(
      "javamail.properties.mail.smtp.host", mailpit.getHost,
      "javamail.properties.mail.smtp.port", mailpit.getMappedPort(1025).toString,
      "micronaut.http.services.mailpit.url", s"http://${mailpit.getHost}:${mailpit.getMappedPort(8025)}"
    )

  @AfterAll
  def cleanup(): Unit = mailpit.close()

  @Test
  def orderService(orderService: OrderService, client: MailpitClient, fromConfiguration: FromConfiguration): Unit =
    val recipient = "example@micronaut.io"
    val orderNumber = UUID.randomUUID().toString
    val text = s"We have received your order $orderNumber. You will receive your product soon."
    val html = s"<html><body><p>$text</p></body></html>"

    orderService.sendOrderEmail(recipient, orderNumber)

    val message = client.getMessage("latest")

    assertNotNull(message)
    assertEquals(fromConfiguration.getFrom.getEmail, message.from.address)
    assertEquals(List(recipient), message.to.asScala.map(_.address).toList)
    assertEquals(s"Order Number: $orderNumber", message.subject)
    assertEquals(text, message.text)
    assertEquals(html, message.html)

class MailpitContainer extends GenericContainer[MailpitContainer](DockerImageName.parse("axllent/mailpit")):
  withExposedPorts(1025, 8025)
  waitingFor(Wait.forHttp("/").forPort(8025))
