plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.yimura.ember"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.yimura.ember"
        // LineageOS 23.2 is Android 16, API 36. The launcher ships inside that ROM.
        minSdk = 36
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        // Library and plugin pins are deliberate: the newest androidx releases need
        // compileSdk 37 and AGP 9.1, and the ROM's SDK is 36. Revisit with the ROM base.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
        // The KTX helpers are one-liners; pulling core-ktx in for them is not worth the dependency.
        disable += "UseKtx"
        // Listing every installed app is the launcher's job; the Play policy this lint check
        // enforces does not apply to a ROM-bundled app.
        disable += "QueryAllPackagesPermission"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.window)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
