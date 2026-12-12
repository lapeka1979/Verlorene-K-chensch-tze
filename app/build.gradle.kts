import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Jeder Build auf GitHub bekommt eine höhere Versionsnummer,
// damit sich die App auf dem Handy einfach aktualisieren lässt.
val buildNummer = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "de.kuechenschaetze.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.kuechenschaetze.app"
        minSdk = 30
        targetSdk = 35
        versionCode = buildNummer
        versionName = "0.1.$buildNummer"

        // Nur Handy-Prozessoren (ARM): hält die App trotz Texterkennung klein.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        // Fester Debug-Schlüssel im Repo: Jede gebaute APK hat dieselbe Signatur,
        // dadurch lassen sich neue Versionen über alte installieren.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    // Datenbank für die Rezepte (liegt nur auf dem Gerät)
    val room = "2.7.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // Texterkennung für Rezeptfotos: Modell steckt in der App, läuft offline, ohne Google-Konto/Play-Dienste
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // Eingebaute Kamera mit Live-Sucher (Scanner-Ansicht), läuft ohne Google-Dienste
    val camerax = "1.4.2"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    testImplementation("junit:junit:4.13.2")
    // echte JSON-Umsetzung für Tests auf dem PC (Android liefert sie erst auf dem Gerät)
    testImplementation("org.json:json:20240303")
}
