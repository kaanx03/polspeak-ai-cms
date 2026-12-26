plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.plugin.spring.boot)
    implementation(libs.plugin.errorprone)
    implementation(libs.plugin.spotless)
    implementation(libs.plugin.openapi.generator)
    implementation(libs.plugin.stubborn.contract)
}
