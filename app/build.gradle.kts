import java.util.Properties
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// One dedicated release signing key for ArrowManga, kept OUTSIDE git in
// <project>/keystore/ (git-ignored, never in repo/zip). Same package + same
// key for every release => updates install over the old app, no uninstall,
// no data loss. Fresh clone without keystore falls back to debug signing.
val keystorePropsFile = rootProject.file("keystore/keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
val hasReleaseKeystore = keystorePropsFile.exists() &&
    rootProject.file("keystore/${keystoreProps.getProperty("storeFile", "")}").exists()
// RENAME HERE when final brand name is chosen (before first release):
val appId = "com.arybishal.arrowmanga" // e.g. com.arybishal.arrowbato
android {
    namespace = appId
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = appId
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "0.3.10"
    }
    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file("keystore/${keystoreProps.getProperty("storeFile")}")
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_UPDATE_CHECK", "true")
        }
        create("play") {
            dimension = "distribution"
            // Play Store build: no self-update/install permission. Ads ARE
            // included (AdMob) => Play listing: Contains ads + Data Safety
            // must declare ad identifiers / data shared with Google.
            buildConfigField("boolean", "ENABLE_UPDATE_CHECK", "false")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
        }
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    // Google Mobile Ads (AdMob) — real app/interstitial IDs in Ads.kt
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    testImplementation("junit:junit:4.13.2")
}

// Gradle worker-daemon connections are unreliable in the build VM;
// compile Java in-process (no Java sources of our own anyway).
tasks.withType<JavaCompile>().configureEach { options.isFork = false }
