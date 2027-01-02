import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "org.navgurukul.mllab"
    compileSdk = 36
    defaultConfig {
        // Fixed for good once the app is on Play.
        applicationId = "org.navgurukul.mllab"
        minSdk = 24
        targetSdk = 36
        versionCode = providers.gradleProperty("appVersionCode").get().toInt()
        versionName = providers.gradleProperty("appVersionName").get()
        // The "Web application" OAuth client id from Google Cloud. Empty: the login screen says so and offers a way in.
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"${providers.gradleProperty("googleClientId").orNull.orEmpty()}\"")
    }
    // Two versions of one app (README, "Two versions"): from GitHub, and from Google Play.
    flavorDimensions += "store"
    productFlavors {
        create("direct") {
            buildConfigField("boolean", "LOGIN", "true")
            buildConfigField("boolean", "SELF_UPDATE", "true")
            // update.json in the repo names the newest version (tools/release.sh). Some networks in India block the first
            // address; the second is a public mirror of the repo that can lag.
            buildConfigField("String", "UPDATE_URLS", "\"https://raw.githubusercontent.com/aftabalam999/ML-app/main/update.json https://cdn.jsdelivr.net/gh/aftabalam999/ML-app@main/update.json\"")
            buildConfigField("boolean", "PYTHON_INSIDE", "false")
            buildConfigField("boolean", "INTERNET", "true")
        }
        create("play") {
            buildConfigField("boolean", "LOGIN", "false")
            buildConfigField("boolean", "SELF_UPDATE", "false")
            buildConfigField("String", "UPDATE_URLS", "\"\"")
            buildConfigField("boolean", "PYTHON_INSIDE", "true")
            buildConfigField("boolean", "INTERNET", "false")
        }
    }
    signingConfigs {
        // The key for uploads to Play. It is never in the repo: its place and passwords come from outside.
        System.getenv("PLAY_KEYSTORE")?.let { path ->
            create("upload") {
                storeFile = file(path)
                storePassword = System.getenv("PLAY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PLAY_KEY_ALIAS")
                keyPassword = System.getenv("PLAY_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // The version from GitHub was first signed with this Mac's debug key, and phones accept updates only from that one.
            // A Play build uses the upload key when it is given; without it the build is only good for testing.
            productFlavors.getByName("direct").signingConfig = signingConfigs.getByName("debug")
            productFlavors.getByName("play").signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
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
    "directImplementation"("androidx.credentials:credentials:1.5.0")
    "directImplementation"("androidx.credentials:credentials-play-services-auth:1.5.0")
    "directImplementation"("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

/** Fetches the Python files named in codelab.json for the Play version, which carries them inside. */
abstract class FetchPython : DefaultTask() {
    @get:InputFile abstract val list: RegularFileProperty
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction fun fetch() {
        val json = groovy.json.JsonSlurper().parse(list.get().asFile) as Map<*, *>
        val dir = output.get().dir("codelab").asFile.apply { deleteRecursively(); mkdirs() }
        for (f in json["files"] as List<*>) {
            f as Map<*, *>
            val file = dir.resolve(f["name"] as String)
            URI("${json["baseUrl"]}${f["name"]}").toURL().openStream().use { from -> file.outputStream().use { to -> from.copyTo(to) } }
            val sum = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { b -> "%02x".format(b) }
            check(sum == f["sha256"]) { "${f["name"]} is not the file codelab.json describes" }
        }
    }
}
val fetchPython = tasks.register<FetchPython>("fetchPython") { list.set(layout.projectDirectory.file("src/main/assets/codelab.json")) }
androidComponents.onVariants(androidComponents.selector().withFlavor("store" to "play")) { it.sources.assets?.addGeneratedSourceDirectory(fetchPython, FetchPython::output) }
