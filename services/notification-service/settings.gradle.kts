pluginManagement { includeBuild("../../gradle/build-logic") }

dependencyResolutionManagement {
    repositories {
        mavenLocal { content { includeGroup("com.polspeak") } }
        mavenCentral { content { excludeGroup("com.polspeak") } }
    }
    versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}

rootProject.name = "notification-service"
