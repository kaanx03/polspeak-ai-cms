plugins { id("polspeak.library-conventions") }

version = libs.versions.common.events.get()

dependencies {
    api(platform(libs.spring.boot.bom))
    api("tools.jackson.core:jackson-databind")
}
