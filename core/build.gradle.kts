import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Pure Kotlin, no Android: the rules (days, streaks, stats, sync merge) live here and are tested in milliseconds.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}

// The golden fixture lives in docs/test_fixtures (made outside the app); tests read it from there.
tasks.withType<Test>().configureEach {
    systemProperty("ana.fixtures", rootProject.file("docs/test_fixtures").absolutePath)
}
