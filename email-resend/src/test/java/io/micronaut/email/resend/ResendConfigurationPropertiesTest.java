package io.micronaut.email.resend;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.exceptions.ConfigurationException;
import io.micronaut.context.exceptions.BeanInstantiationException;
import io.micronaut.email.EmailSender;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResendConfigurationPropertiesTest {

    @Test
    void enabledByDefault() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of("resend.api-key", "re_xxx"))) {
            ResendConfiguration configuration = ctx.getBean(ResendConfiguration.class);

            assertTrue(configuration.isEnabled());
            assertEquals("re_xxx", configuration.getApiKey());
        }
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

    /**
     * The setter rejects invalid keys without Micronaut Validation, and does not echo the key in the message.
     */
    @Test
    void setterRejectsInvalidApiKeys() {
        ResendConfigurationProperties properties = new ResendConfigurationProperties();

        assertAll(Stream.of("", " ", "re_xxx\n", "re_xxx ", "re_x\u00e9")
            .map(apiKey -> () -> {
                ConfigurationException e = assertThrows(ConfigurationException.class, () -> properties.setApiKey(apiKey));
                assertEquals("resend.api-key must be a Resend API key: printable ASCII characters, without spaces or line breaks",
                    e.getMessage());
            }));
    }

    @Test
    void apiKeyWithATrailingLineBreakFailsWhenTheBeanIsCreated() {
        try (ApplicationContext ctx = ApplicationContext.run(Map.of("resend.api-key", "re_secret\n"))) {
            BeanInstantiationException e = assertThrows(BeanInstantiationException.class,
                () -> ctx.getBean(ResendConfiguration.class));

            assertTrue(causes(e).anyMatch(ConfigurationException.class::isInstance));
            assertFalse(causes(e).anyMatch(cause -> String.valueOf(cause.getMessage()).contains("re_secret")));
        }
    }

    private static Stream<Throwable> causes(Throwable e) {
        return Stream.iterate(e, Objects::nonNull, Throwable::getCause);
    }
}
