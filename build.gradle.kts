// Tasks that run in every included build.
listOf("build", "check", "spotlessApply", "clean").forEach { name ->
    tasks.register(name) {
        group = "polspeak"
        description = "Runs '$name' in all services and libraries."
        dependsOn(gradle.includedBuilds.filter { it.name != "build-logic" }.map { it.task(":$name") })
    }
}

tasks.register("publishLibraries") {
    group = "polspeak"
    description = "Publishes the shared libraries to the local Maven repository."
    dependsOn(
        listOf("common-web", "common-events").map {
            gradle.includedBuild(it).task(":publishToMavenLocal")
        }
    )
}
