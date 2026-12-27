// Joins the separate builds. Each of them also works on its own, for example:
//   ./gradlew -p services/user-service build
rootProject.name = "polspeak"

listOf("common-web", "common-events", "common-telemetry").forEach { includeBuild("libs/$it") }

listOf(
        "discovery-server",
        "api-gateway",
        "user-service",
        "content-service",
        "classroom-service",
        "notification-service",
        "ai-service",
    )
    .forEach { includeBuild("services/$it") }
