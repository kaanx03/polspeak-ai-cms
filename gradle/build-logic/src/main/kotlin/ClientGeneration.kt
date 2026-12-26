import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

/**
 * Generates a client of another service from the API description that service publishes, in the
 * package com.polspeak.<this service>.client.<other service>. Only the named groups of operations
 * (tags) and data classes are generated.
 */
fun Project.generatedClient(service: String, apis: List<String>, models: List<String>) {
    val target = service.substringBefore("-")
    val title = target.replaceFirstChar { it.uppercase() }
    val clientPackage = "com.polspeak.${name.substringBefore("-")}.client.$target"
    val output = layout.buildDirectory.dir("generated/$target-client")

    val description = configurations.create("${target}Description")
    dependencies.add(description.name, "com.polspeak:$service:0.1.0:openapi@yaml")

    val generate =
        tasks.register<GenerateTask>("generate${title}Client") {
            group = "build"
            this.description = "Generates the client for the internal API of $service."
            generatorName.set("spring")
            library.set("spring-http-interface")
            inputSpec.fileProvider(description.elements.map { it.single().asFile })
            outputDir.set(output)
            apiPackage.set(clientPackage)
            modelPackage.set("$clientPackage.model")
            modelNameSuffix.set("Dto")
            typeMappings.put("OffsetDateTime", "java.time.Instant")
            globalProperties.set(
                mapOf("apis" to apis.joinToString(","), "models" to models.joinToString(","))
            )
            cleanupOutput.set(true)
            configOptions.set(
                mapOf(
                    "useSpringBoot4" to "true",
                    "useJackson3" to "true",
                    "useTags" to "true",
                    "openApiNullable" to "false",
                    "documentationProvider" to "none",
                    "useBeanValidation" to "false",
                )
            )
        }

    extensions.getByType<SourceSetContainer>().named("openapi") {
        java.srcDir(generate.map { output.get().dir("src/main/java") })
    }
}
