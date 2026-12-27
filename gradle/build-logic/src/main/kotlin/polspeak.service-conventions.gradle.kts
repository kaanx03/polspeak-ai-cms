// A runnable Spring Boot service.
plugins {
    id("polspeak.java-conventions")
    id("org.springframework.boot")
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    implementation(platform(catalog.findLibrary("spring-cloud-bom").get()))
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation(catalog.findLibrary("common-telemetry").get())
}

// The service is started from its jar; a second jar without dependencies is not needed.
tasks.jar { enabled = false }

tasks.bootRun { jvmArgs("-Xmx192m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1") }
