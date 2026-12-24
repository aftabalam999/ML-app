plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "org.navgurukul.mllab"
    compileSdk = 36
    defaultConfig {
        // Working id: decide the real one before the first Play upload, it can never change after that.
        applicationId = "org.navgurukul.mllab"
        minSdk = 24
        targetSdk = 36
        versionCode = providers.gradleProperty("appVersionCode").get().toInt()
        versionName = providers.gradleProperty("appVersionName").get()
        // The "Web application" OAuth client id from Google Cloud. Empty: the login screen says so and offers a way in.
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"${providers.gradleProperty("googleClientId").orNull.orEmpty()}\"")
    }
    buildTypes {
        // Only release builds look for updates: update.json in the repo names the newest version (tools/release.sh).
        debug { buildConfigField("String", "UPDATE_URLS", "\"\"") }
        release {
            // Some networks in India block the first address; the second is a public mirror of the repo that can lag.
            buildConfigField("String", "UPDATE_URLS", "\"https://raw.githubusercontent.com/aftabalam999/ML-app/main/update.json https://cdn.jsdelivr.net/gh/aftabalam999/ML-app@main/update.json\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Prototype only: signed with the debug key so it can be installed by hand.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions.unitTests.isIncludeAndroidResources = true
}
kotlin { jvmToolchain(21) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.material3:material3")
    // Only the icons named in Icons.kt end up in the APK; R8 drops the rest.
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
