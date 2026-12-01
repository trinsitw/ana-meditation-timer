plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

room {
    schemaDirectory("$projectDir/schemas")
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
        versionCode = 17
        versionName = "0.5.0"
        // Test tools (Simulate Android closing Ana) exist in test builds only; the Play bundle is built with -Pplay.
        buildConfigField("boolean", "TEST_TOOLS", if (project.hasProperty("play")) "false" else "true")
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

// Each test class gets a fresh JVM: Engine is a process-wide object, as in the app.
tasks.withType<Test>().configureEach {
    forkEvery = 1
    System.getProperty("ana.shots")?.let { systemProperty("ana.shots", it) }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.play.services.auth)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
