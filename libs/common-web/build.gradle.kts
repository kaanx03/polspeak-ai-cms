plugins { id("polspeak.library-conventions") }

version = libs.versions.common.web.get()

dependencies {
    api(platform(libs.spring.boot.bom))
    api("org.springframework.boot:spring-boot-starter-webmvc")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation(platform(libs.spring.cloud.bom))
    implementation("org.springframework.cloud:spring-cloud-commons")
    implementation(libs.resilience4j.circuitbreaker)
    implementation("org.springframework:spring-tx") // exceptions of the data access layer
}
