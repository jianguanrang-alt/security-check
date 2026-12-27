import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

repositories {
    mavenCentral()
    google()
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
}

compose.desktop {
    application {
        mainClass = "com.example.securitycheck.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.AppImage)
            packageName = "SecurityCheck"
            packageVersion = "1.0.0"
            description = "Local security check for Windows desktop"
            vendor = "security-check"
        }
    }
}
