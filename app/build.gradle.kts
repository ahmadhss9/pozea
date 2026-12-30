plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }

android { namespace = "com.pozea.app"; compileSdk = 37
    buildFeatures.buildConfig = true
    listOf("GOOGLE_CLIENT_ID", "POSE_FEED").forEach {
        defaultConfig.buildConfigField("String", it, "\"${providers.gradleProperty(it).orNull.orEmpty()}\"")
    }
    defaultConfig { applicationId = "com.pozea.app"; minSdk = 29; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }
    buildFeatures { compose = true }
}

dependencies {
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.mlkit:pose-detection:18.0.0-beta5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom); androidTestImplementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui"); implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3"); implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
}
