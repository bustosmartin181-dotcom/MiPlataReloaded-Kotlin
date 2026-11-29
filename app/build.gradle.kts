plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Número de versión: en GitHub Actions sale del número de ejecución
val numero = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.miplata.reloaded"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.miplata.reloaded"
        minSdk = 26
        targetSdk = 36
        versionCode = numero
        versionName = "12.0.$numero"
    }

    // Siempre la misma clave: así cada APK nuevo se instala ENCIMA del anterior, sin desinstalar.
    // La clave NO está en el repo: GitHub Actions la arma desde los secretos MIPLATA_KEYSTORE y MIPLATA_CLAVE.
    val rutaClave = System.getenv("MIPLATA_KEYSTORE")
    val contrasena = System.getenv("MIPLATA_CLAVE")
    val hayClaveFija = !rutaClave.isNullOrEmpty() && !contrasena.isNullOrEmpty()
    signingConfigs {
        if (hayClaveFija) create("fija") {
            storeFile = file(rutaClave!!)
            storePassword = contrasena
            keyAlias = "miplata"
            keyPassword = contrasena
        }
    }

    buildTypes {
        // Sin clave fija se usa la clave de prueba (sirve para probar; puede pedir desinstalar al actualizar)
        val firma = if (hayClaveFija) signingConfigs.getByName("fija") else signingConfigs.getByName("debug")
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = firma
        }
        getByName("debug") {
            signingConfig = firma
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // El lector de texto de la foto (ML Kit) necesita sus modelos sin comprimir dentro del APK
    androidResources { noCompress += listOf("tflite", "binarypb", "fb", "bincfg", "pb", "conv_model", "lstm_model") }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")      // charla en vivo con Gemini (WebSocket)
    // Leer la foto de la planilla del taller en el teléfono, sin internet
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Gemini Nano en el teléfono (AICore): la IA ya viene en Android, la app no la trae adentro
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta5")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.glance:glance-appwidget:1.2.0")
    implementation("androidx.glance:glance-material3:1.2.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.ui:ui-tooling-preview")

    testImplementation("junit:junit:4.13.2")
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
