import net.ltgt.gradle.errorprone.errorprone

// Rules for every Java build: language level, formatting, static analysis and test types.
plugins {
    java
    id("net.ltgt.errorprone")
    id("com.diffplug.spotless")
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun version(alias: String): String = catalog.findVersion(alias).get().requiredVersion

group = "com.polspeak"

java { toolchain { languageVersion = JavaLanguageVersion.of(version("java")) } }

dependencies {
    val bom = platform(catalog.findLibrary("spring-boot-bom").get())
    implementation(bom)
    annotationProcessor(bom)
    errorprone(catalog.findLibrary("errorprone-core").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial,-classfile", "-Werror"))
    options.errorprone.disableWarningsInGeneratedCode = true
    options.errorprone.excludedPaths = ".*/build/generated.*"
}

spotless {
    java {
        target("src/*/java/**/*.java")
        googleJavaFormat(version("google-java-format"))
        removeUnusedImports()
    }
}

testing {
    suites {
        withType<JvmTestSuite>().configureEach {
            useJUnitJupiter()
            dependencies {
                implementation(platform(catalog.findLibrary("spring-boot-bom").get()))
                implementation("org.springframework.boot:spring-boot-starter-test")
            }
        }
        // Tests that need a running PostgreSQL, Kafka or Redis (Testcontainers).
        register<JvmTestSuite>("integrationTest") {
            dependencies {
                implementation(sourceSets.main.get().output)
                implementation(sourceSets.test.get().output)
            }
            targets.configureEach { testTask.configure { shouldRunAfter(tasks.test) } }
        }
    }
}

// Integration tests may use everything the unit tests and the main code use.
configurations.named("integrationTestImplementation") { extendsFrom(configurations.testImplementation.get()) }
configurations.named("integrationTestRuntimeOnly") { extendsFrom(configurations.testRuntimeOnly.get()) }

tasks.withType<Test>().configureEach {
    maxHeapSize = "384m"
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}

tasks.check { dependsOn(testing.suites.named("integrationTest")) }
