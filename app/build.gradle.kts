plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.noctis.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.noctis.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 11
        versionName = "0.11"
        val apiUrl = providers.gradleProperty("NOCTIS_API_URL").orElse("").get()
        buildConfigField("String", "NOCTIS_API_URL", "\"$apiUrl\"")
    }
    buildFeatures { compose = true; buildConfig = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
