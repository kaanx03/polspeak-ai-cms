plugins { id("polspeak.contract-conventions") }

version = "0.1.0"

dependencies {
    implementation(libs.common.web)
    implementation(libs.common.events)
    implementation(libs.tika.core)
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation(libs.archunit)
    testImplementation(libs.jqwik)
    testImplementation(libs.stubborn.stub.runner)
    testImplementation(platform(libs.jetty.ee10.bom)) // the stubs need the same Jetty as Spring Boot
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
}
