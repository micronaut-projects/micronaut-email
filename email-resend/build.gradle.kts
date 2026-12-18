plugins {
    id("io.micronaut.build.internal.email-module")
}
dependencies {
    annotationProcessor(mnSerde.micronaut.serde.processor)
    annotationProcessor(mnValidation.micronaut.validation.processor)
    api(projects.micronautEmail)
    api(mnSerde.micronaut.serde.api)
    api(mn.jackson.annotations)
    implementation(mn.micronaut.http.client.core)
    implementation(mnReactor.micronaut.reactor)

    testAnnotationProcessor(mn.micronaut.inject.java)
    testAnnotationProcessor(mnSerde.micronaut.serde.processor)
    testAnnotationProcessor(mnValidation.micronaut.validation.processor)
    testImplementation(mn.micronaut.http.client)
    testImplementation(mn.micronaut.http.server.netty)
    testImplementation(mnLogging.logback.classic)
    testImplementation(mnSerde.micronaut.serde.jackson)
    testImplementation(mnValidation.micronaut.validation)
    testImplementation(projects.testSuiteUtils)
    testImplementation(projects.micronautEmailMailpitHttpClient)
}
micronautBuild {
    binaryCompatibility.enabled = false
    testFramework = io.micronaut.build.TestFramework.JUNIT6
}
