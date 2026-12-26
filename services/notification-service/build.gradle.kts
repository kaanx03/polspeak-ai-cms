import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins { id("polspeak.api-conventions") }

version = "0.1.0"

dependencies {
    implementation(libs.common.web)
    implementation(libs.common.events)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("com.h2database:h2") // only used by the profile "lab"

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation(libs.stubborn.stub.runner)
    testImplementation(platform(libs.jetty.ee10.bom)) // the stubs need the same Jetty as Spring Boot
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-kafka")
}

// The controllers are generated too; the service implements their delegates.
tasks.named<GenerateTask>("generateApi") {
    configOptions.put("interfaceOnly", "false")
    configOptions.put("delegatePattern", "true")
    // The generated controllers need default methods, and these need the class ApiUtil.
    configOptions.put("skipDefaultInterface", "false")
    globalProperties.put("supportingFiles", "ApiUtil.java")
}
