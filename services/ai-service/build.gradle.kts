import org.openapitools.generator.gradle.plugin.tasks.GenerateTask
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.ZipInputStream

plugins { id("polspeak.contract-conventions") }

version = "0.1.0"

dependencies {
    implementation(libs.common.web)
    implementation(libs.common.events)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation(libs.spring.ai.openai) {
        exclude(group = "com.azure") // only for models at Azure
    }
    implementation(libs.resilience4j.circuitbreaker)
    implementation(libs.resilience4j.timelimiter)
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

// The client of content-service is generated from the API description that service publishes.
val contentDescription = configurations.create("contentDescription")

dependencies { contentDescription("com.polspeak:content-service:0.1.0:openapi@yaml") }

val contentClient = layout.buildDirectory.dir("generated/content-client")

val generateContentClient =
    tasks.register<GenerateTask>("generateContentClient") {
        group = "build"
        description = "Generates the client for the internal API of content-service."
        generatorName = "spring"
        library = "spring-http-interface"
        inputSpec.fileProvider(contentDescription.elements.map { it.single().asFile })
        outputDir = contentClient
        apiPackage = "com.polspeak.ai.client.content"
        modelPackage = "com.polspeak.ai.client.content.model"
        modelNameSuffix = "Dto"
        globalProperties =
            mapOf(
                "apis" to "Internal",
                "models" to "TopicContext,LessonSummary,RelatedLessonsRequest,LessonExcerpt,LessonDuplicate,Problem,FieldError,CefrLevel,TopicCategory,LessonStatus",
            )
        cleanupOutput = true
        configOptions =
            mapOf(
                "useSpringBoot4" to "true",
                "useJackson3" to "true",
                "useTags" to "true",
                "openApiNullable" to "false",
                "documentationProvider" to "none",
                "useBeanValidation" to "false",
            )
    }

sourceSets.named("openapi") {
    java.srcDir(generateContentClient.map { contentClient.get().dir("src/main/java") })
}

/** Downloads the word lists of the level estimator and keeps the parts that are used. */
abstract class PackLexicon : DefaultTask() {
    /** Address of each file and the SHA-256 it must have. */
    @get:Input abstract val sources: MapProperty<String, String>

    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun pack() {
        val target = output.get().asFile.resolve("lexicon")
        target.mkdirs()
        val words = StringBuilder("headword,CEFR\n")
        val irregular = StringBuilder()
        sources.get().forEach { (address, checksum) ->
            val file = fetch(address, checksum)
            if (file.name.endsWith(".zip")) {
                unpackExceptions(file, irregular)
            } else {
                appendColumns(file, words)
            }
        }
        target.resolve("words.csv").writeText(words.toString())
        target.resolve("irregular.txt").writeText(irregular.toString())
    }

    private fun fetch(address: String, checksum: String): File {
        val file = temporaryDir.resolve(address.substringAfterLast('/'))
        if (!file.exists() || sha256(file) != checksum) {
            download(address, file)
        }
        val actual = sha256(file)
        check(actual == checksum) { "Unexpected content of $address: SHA-256 is $actual" }
        return file
    }

    /** Tries again after a pause, because the servers of the lists are sometimes unavailable. */
    private fun download(address: String, file: File) {
        val pauses = listOf(2L, 10L, 30L)
        for (attempt in 0..pauses.size) {
            try {
                val connection = URI.create(address).toURL().openConnection()
                connection.connectTimeout = 20_000
                connection.readTimeout = 60_000
                connection.getInputStream().use { input -> file.outputStream().use { input.copyTo(it) } }
                return
            } catch (e: IOException) {
                if (attempt == pauses.size) throw e
                logger.warn("Download of {} failed, trying again in {} s: {}", address, pauses[attempt], e.message)
                Thread.sleep(pauses[attempt] * 1000)
            }
        }
    }

    private fun sha256(file: File): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file.readBytes()))

    private fun appendColumns(file: File, words: StringBuilder) {
        val separator = Regex(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")
        val lines = file.readLines().filter { it.isNotBlank() }
        val header = lines.first().removePrefix("\uFEFF").split(separator)
        val headword = header.indexOf("headword")
        val level = header.indexOf("CEFR")
        check(headword >= 0 && level >= 0) { "Missing columns in ${file.name}" }
        lines.drop(1).forEach {
            val cells = it.split(separator)
            words.append(cells[headword].trim('"')).append(',').append(cells[level].trim('"')).append('\n')
        }
    }

    private fun unpackExceptions(file: File, irregular: StringBuilder) {
        val wanted = setOf("noun.exc", "verb.exc", "adj.exc", "adv.exc").map { "wordnet/$it" }.toSet()
        var found = 0
        ZipInputStream(file.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.filter { it.name in wanted }.forEach { _ ->
                irregular.append(zip.readBytes().decodeToString().trimEnd()).append('\n')
                found++
            }
        }
        check(found == wanted.size) { "Missing exception lists in ${file.name}" }
    }
}

val wordLists = "https://raw.githubusercontent.com/openlanguageprofiles/olp-en-cefrj/d4e45b75b38f27b30dfc5c44d8c571aec7e7092f"

val packLexicon =
    tasks.register<PackLexicon>("packLexicon") {
        group = "build"
        description = "Downloads and packs the word lists of the level estimator."
        sources.put(
            "$wordLists/cefrj-vocabulary-profile-1.5.csv",
            "b0dd3c635f1c9a4fdf1490c7e5b7c48e8bbe55b652ad0c9860a95f98e10ae498",
        )
        sources.put(
            "$wordLists/octanove-vocabulary-profile-c1c2-1.0.csv",
            "18c33a407f2f89f7b8de9671c6d45fe3ea0bce45e7d2d7dcaab48d73e0f7b380",
        )
        sources.put(
            "https://raw.githubusercontent.com/nltk/nltk_data/550b6625bcef1f2abff2ff770a5a0d272c9c6b2a/packages/corpora/wordnet.zip",
            "cbda5ea6eef7f36a97a43d4a75f85e07fccbb4f23657d27b4ccbc93e2646ab59",
        )
        output = layout.buildDirectory.dir("generated/lexicon")
    }

sourceSets.main { resources.srcDir(packLexicon) }
