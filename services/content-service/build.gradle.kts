plugins { id("polspeak.service-conventions") }

version = "0.1.0"

dependencies {
    implementation(libs.common.web)
    implementation("org.springframework.boot:spring-boot-starter-webmvc")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}
