// For a service that others depend on. Tests are generated from the examples in contracts/http and
// contracts/events, and the same examples are published as stubs for the callers and listeners.
plugins {
    id("polspeak.api-conventions")
    id("sh.stubborn.contract")
    `maven-publish`
}

val basePackage = "com.polspeak." + name.substringBefore("-") + ".contract"
val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

contracts {
    contractsDslDir = layout.projectDirectory.dir("contracts")
    excludedFiles = listOf("openapi.yaml")
    // One base class for each kind of contract: HttpBase and EventsBase
    basePackageForTests = basePackage
    baseClassMappings {
        baseClassMapping(".*http.*", "$basePackage.HttpBase")
        baseClassMapping(".*events.*", "$basePackage.EventsBase")
    }
}

dependencies {
    "contractTestImplementation"(catalog.findLibrary("stubborn-verifier").get())
    "contractTestImplementation"("org.springframework.security:spring-security-test")
}

// The generated tests are not our code; the strict checks do not apply to them.
tasks.named<JavaCompile>("compileContractTestJava") {
    options.compilerArgs = listOf("-parameters", "-Xlint:none")
}

publishing {
    publications.register<MavenPublication>("contracts") {
        artifact(tasks.named("verifierStubsJar"))
        artifact(layout.projectDirectory.file("contracts/openapi.yaml")) { classifier = "openapi" }
    }
}

tasks.check { dependsOn("contractTest") }
