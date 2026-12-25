plugins { id("polspeak.library-conventions") }

version = libs.versions.common.web.get()

dependencies {
    api(platform(libs.spring.boot.bom))
    api("org.springframework.boot:spring-boot-starter-webmvc")
}
