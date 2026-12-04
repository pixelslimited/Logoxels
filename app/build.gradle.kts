plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ng.pixelslimited.logoxels"
    compileSdk = 36

    defaultConfig {
        applicationId = "ng.pixelslimited.logoxels"
        minSdk = 26
        targetSdk = 35
        // CI passes -PbuildNumber so every release has a higher versionCode than the last.
        val build = (project.findProperty("buildNumber") as String?)?.toIntOrNull() ?: 1
        versionCode = build
        versionName = "0.1.$build"
        buildConfigField("String", "ICODE_ENDPOINT", "\"" + (System.getenv("ICODE_ENDPOINT") ?: "") + "\"")
        buildConfigField("String", "ICODE_TOKEN", "\"" + (System.getenv("ICODE_TOKEN") ?: "") + "\"")
    }

    // Release key comes from the environment (GitHub secrets in CI); never committed.
    val keyFile = System.getenv("LOGOXELS_KEYSTORE")
    val keyPass = System.getenv("LOGOXELS_STORE_PASS")
    if (keyFile != null && keyPass != null) {
        signingConfigs {
            create("shared") {
                storeFile = file(keyFile)
                storePassword = keyPass
                keyAlias = "logoxels"
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        debug { signingConfigs.findByName("shared")?.let { signingConfig = it } }
        release {
            signingConfigs.findByName("shared")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("io.github.kyant0:backdrop:1.0.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.work:work-runtime-ktx:2.10.2")
    implementation("androidx.graphics:graphics-path:1.0.1")
    testImplementation("junit:junit:4.13.2")
}
