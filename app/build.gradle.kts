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

    // One public development key, so a build from any checkout installs over another with the
    // user's data intact. A mismatched key forces an uninstall, and an uninstall deletes the
    // data. It is not a secret: sideload and debug builds only, and the ROM re-signs the release APK.
    signingConfigs {
        create("dev") {
            storeFile = rootProject.file("signing/ember-dev.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("dev")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // The release build, signed with the debug key so it installs with adb. A debug build
        // runs Compose with no optimisation and janks on a 120 Hz screen; judge smoothness on
        // this one. The ROM build uses the unsigned release APK and is signed by the platform key.
        create("sideload") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("dev")
            matchingFallbacks += "release"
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
    // Installs the baseline profiles Compose ships, so the first frames are not interpreted.
    implementation(libs.profileinstaller)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    // Android's org.json is a stub on the JVM; this is the same API for the unit tests.
    testImplementation(libs.json)
}
