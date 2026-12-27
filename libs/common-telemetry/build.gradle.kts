plugins { id("polspeak.library-conventions") }

version = libs.versions.common.telemetry.get()

dependencies {
    api(platform(libs.spring.boot.bom))
    api("org.springframework.boot:spring-boot-starter-opentelemetry")
    implementation(libs.opentelemetry.logback.appender)

    // Present in every service; which web stack it is differs.
    compileOnly("org.springframework:spring-web")
    compileOnly("jakarta.servlet:jakarta.servlet-api")
}
