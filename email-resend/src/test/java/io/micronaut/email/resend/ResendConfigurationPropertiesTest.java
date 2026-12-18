package io.micronaut.email.resend;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.exceptions.BeanInstantiationException;
import io.micronaut.core.beans.BeanIntrospection;
import io.micronaut.email.EmailSender;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResendConfigurationPropertiesTest {

    @Test
    void defaults() {
        ResendConfigurationProperties properties = new ResendConfigurationProperties();

        assertTrue(ResendConfigurationProperties.DEFAULT_ENABLED);
        assertTrue(properties.isEnabled());
        assertNull(properties.getApiKey());
    }

    @Test
    void settersAndGetters() {
        ResendConfigurationProperties properties = new ResendConfigurationProperties();

        properties.setEnabled(false);
        properties.setApiKey("re_xxx");

        assertFalse(properties.isEnabled());
        assertEquals("re_xxx", properties.getApiKey());

        properties.setEnabled(true);
        assertTrue(properties.isEnabled());
    }

    @Test
    void isIntrospectedForConfigurationBinding() {
        assertDoesNotThrow(() -> BeanIntrospection.getIntrospection(ResendConfigurationProperties.class));
    }

    @Test
    void propertyNames() {
        assertEquals("resend", ResendConfiguration.PREFIX);
        assertEquals("resend.enabled", ResendConfiguration.PROPERTY_ENABLED);
    }

    @Test
    void explicitlyEnabledBindsProperties() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of(
            ResendConfiguration.PROPERTY_ENABLED, true,
            "resend.api-key", "re_xxx"
        ))) {
            ResendConfiguration configuration = ctx.getBean(ResendConfiguration.class);

            assertInstanceOf(ResendConfigurationProperties.class, configuration);
            assertTrue(configuration.isEnabled());
            assertEquals("re_xxx", configuration.getApiKey());
        }
    }

    @Test
    void integrationRequiresAnApiKey() {
        try (ApplicationContext ctx = ApplicationContext.run()) {
            assertFalse(ctx.containsBean(ResendConfiguration.class));
            assertFalse(ctx.containsBean(ResendEmailSender.class));
            assertFalse(ctx.containsBean(EmailSender.class));
        }
    }

    @Test
    void configurationIsASingleton() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of("resend.api-key", "re_xxx"))) {
            assertSame(ctx.getBean(ResendConfiguration.class), ctx.getBean(ResendConfiguration.class));
        }
    }

    @Test
    void disabledIntegrationDoesNotLoadConfiguration() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of(
            ResendConfiguration.PROPERTY_ENABLED, false,
            "resend.api-key", "re_xxx"
        ))) {
            assertFalse(ctx.containsBean(ResendConfiguration.class));
        }
    }

    @Test
    void blankApiKeyFailsValidation() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of("resend.api-key", " "))) {
            BeanInstantiationException e = assertThrows(BeanInstantiationException.class,
                () -> ctx.getBean(ResendConfiguration.class));
            assertTrue(e.getMessage().contains("apiKey"), e.getMessage());
        }
    }
}
