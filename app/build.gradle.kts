plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.davenn.minimal"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.davenn.minimal"
        minSdk = 29
        targetSdk = 36
        // CI passes the run number, so every build is newer than the last;
        // Play refuses an upload whose versionCode it has seen before.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "0.2"
    }

    // The upload key lives only in GitHub secrets (see .github/workflows/build.yml).
    // Without it, as on a local machine, release builds fall back to the debug key.
    val keystore = System.getenv("SIGNING_KEYSTORE")
    signingConfigs {
        if (keystore != null) {
            create("upload") {
                storeFile = file(keystore)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_STORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// No dependencies on purpose: everything here is plain Android framework,
// so the APK stays tiny and there is nothing to keep up to date.
