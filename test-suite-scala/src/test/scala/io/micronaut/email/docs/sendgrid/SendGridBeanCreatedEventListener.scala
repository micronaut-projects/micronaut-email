package io.micronaut.email.docs.sendgrid

import com.sendgrid.SendGrid
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import jakarta.inject.Singleton

@Requires(property = "spec.name", value = "SendGridBeanCreatedEventListenerTest")
//tag::clazz[]
@Singleton
class SendGridBeanCreatedEventListener extends BeanCreatedEventListener[SendGrid]:

  override def onCreated(event: BeanCreatedEvent[SendGrid]): SendGrid =
    val sendGrid = event.getBean
    sendGrid.setRateLimitSleep(5000)
    sendGrid
//end::clazz[]
