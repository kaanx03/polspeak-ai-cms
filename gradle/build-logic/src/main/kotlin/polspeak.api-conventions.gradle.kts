import net.ltgt.gradle.errorprone.errorprone
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

// Generates the controllers, their delegate interfaces and the data classes of a service from its
// contracts/openapi.yaml. The service implements the delegates.
plugins {
    id("polspeak.service-conventions")
    id("org.openapi.generator")
}

val basePackage = "com.polspeak." + name.substringBefore("-") + ".api"
val generated = layout.buildDirectory.dir("generated/openapi")

val generateApi =
    tasks.register<GenerateTask>("generateApi") {
        group = "build"
        description = "Generates the server code from contracts/openapi.yaml."
        generatorName = "spring"
        library = "spring-boot"
        inputSpec = layout.projectDirectory.file("contracts/openapi.yaml")
        outputDir = generated
        apiPackage = basePackage
        modelPackage = "$basePackage.model"
        modelNameSuffix = "Dto"
        generateApiTests = false
        generateModelTests = false
        // The default methods of the generated interfaces use the class ApiUtil.
        globalProperties = mapOf("apis" to "", "models" to "", "supportingFiles" to "ApiUtil.java")
        typeMappings = mapOf("OffsetDateTime" to "java.time.Instant")
        cleanupOutput = true
        configOptions =
            mapOf(
                "useSpringBoot4" to "true",
                "useJackson3" to "true",
                "delegatePattern" to "true",
                "useTags" to "true",
                // A field sent as null differs from a field that was not sent.
                "openApiNullable" to "true",
                "documentationProvider" to "none",
                "useResponseEntity" to "true",
                "containerDefaultToNull" to "true",
            )
    }

// Generated code has its own source set, so that the strict checks apply to written code only.
val openapi = sourceSets.create("openapi") {
    java.srcDir(generateApi.map { generated.get().dir("src/main/java") })
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    val api = openapi.implementationConfigurationName
    api(platform(catalog.findLibrary("spring-boot-bom").get()))
    api("org.springframework.boot:spring-boot-starter-webmvc")
    api("org.springframework.boot:spring-boot-starter-validation")
    api(catalog.findLibrary("jackson-nullable").get())
    implementation(catalog.findLibrary("jackson-nullable").get())
    implementation(openapi.output)
    implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
}

// Tests run without the discovery server.
tasks.withType<Test>().configureEach { systemProperty("eureka.client.enabled", "false") }

tasks.named<JavaCompile>(openapi.compileJavaTaskName) {
    options.compilerArgs = listOf("-parameters", "-nowarn", "-Xlint:none")
    options.errorprone.enabled = false
}
