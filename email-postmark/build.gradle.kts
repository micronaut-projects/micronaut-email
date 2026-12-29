plugins {
    id("io.micronaut.build.internal.email-module")
}

dependencies {
    api(libs.managed.postmark)
    api(projects.micronautEmail)
    implementation(mn.reactor)
    testImplementation(mn.micronaut.http)
    testImplementation(projects.testSuiteUtils)

    constraints {
        api(libs.httpclient5) {
            because("Postmark 1.13.0 brings vulnerable HttpClient 5.5 and HttpCore 5.3.4 versions")
        }
        runtimeOnly(libs.tika.core) {
            because("Older versions have security vulnerabilities")
        }
    }
}
