plugins { id("polspeak.contract-conventions") }

version = "0.1.0"

dependencies {
    implementation(libs.common.web)
    implementation(libs.common.events)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation(libs.shedlock.spring)
    implementation(libs.shedlock.jdbc)
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation(libs.archunit)
    testImplementation(libs.stubborn.stub.runner)
    testImplementation(platform(libs.jetty.ee10.bom)) // the stubs need the same Jetty as Spring Boot
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
}

generatedClient(
    "user-service",
    apis = listOf("LearnerAccounts"),
    models = listOf("NewLearnerAccount", "LearnerAccount", "Problem", "FieldError"),
)

generatedClient(
    "content-service",
    apis = listOf("Internal"),
    // All data classes of the group, also of the operations that are not called here.
    models =
        listOf(
            "TopicContext",
            "LessonSummary",
            "RelatedLessonsRequest",
            "LessonExcerpt",
            "LessonDuplicate",
            "Problem",
            "FieldError",
            "CefrLevel",
            "TopicCategory",
            "LessonStatus",
        ),
)
