plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    // Permanent once on Google Play (docs/design.md section 8).
    namespace = "com.cannygrind.ana"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.cannygrind.ana"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
    }

    // A shared test key in the repository, so every test build has the same SHA-1 (the one for the Drive OAuth client
    // of test builds, docs/google-drive-setup.md). Not a secret; Play never accepts it. Release bundles are signed by
    // the upload key, which lives only in GitHub secrets.
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("keystore/test.keystore")
            storePassword = "android"
            keyAlias = "test"
            keyPassword = "android"
        }
        create("test") {
            storeFile = rootProject.file("keystore/test.keystore")
            storePassword = "android"
            keyAlias = "test"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Test APKs for the owner's phones; the Play bundle gets the upload key in CI (Stage 7).
            signingConfig = signingConfigs.getByName("test")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        // Manual and FAQ are shipped word for word from docs/help (design 3.8): one source, never copied by hand.
        getByName("main").assets.directories.add(layout.buildDirectory.dir("generated/helpAssets").get().asFile.path)
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    // English and Thai only; drops the libraries' other translations.
    androidResources {
        localeFilters += listOf("en", "th")
    }
}

val copyHelp by tasks.registering(Copy::class) {
    from(rootProject.file("docs/help")) { include("*.md") }
    into(layout.buildDirectory.dir("generated/helpAssets/help"))
}
tasks.named("preBuild") { dependsOn(copyHelp) }

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
