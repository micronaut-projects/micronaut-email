plugins {
    `java-library`
    id("io.micronaut.build.internal.email-tests")
    id("io.micronaut.build.internal.typescript")
}

dependencies {
    typescriptCompiler(mnValidation.micronaut.validation.processor)

    // The Java helper in src/test/java (io.micronaut.email.docs.MailpitTestConfigurer) is processed by javac
    testAnnotationProcessor(platform(mn.micronaut.core.bom))
    testAnnotationProcessor(mn.micronaut.inject.java)

    testImplementation("io.micronaut:micronaut-context-typescript")
    testImplementation(mnValidation.micronaut.validation)

    testImplementation(mnTest.micronaut.test.junit5)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(mnTest.junit.platform.launcher)

    testImplementation(projects.testSuiteUtils)
    testImplementation(projects.micronautEmail)
    testImplementation(projects.micronautEmailMailpitHttpClient)
    testImplementation(projects.micronautEmailTemplate)
    testImplementation(projects.micronautEmailSendgrid)
    testImplementation(mn.micronaut.http.client)
    testImplementation(mnSerde.micronaut.serde.jackson)
    testImplementation(mnViews.micronaut.views.velocity)
    testImplementation(projects.micronautEmailJavamail)
    testRuntimeOnly(libs.managed.eclipse.angus)
    testRuntimeOnly(mnLogging.logback.classic)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
