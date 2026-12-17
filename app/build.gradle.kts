plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.qinbly.teste"
    compileSdk = 35

    defaultConfig {
        // Pacote do app (não mudar: o login com Google está registrado com ele).
        applicationId = "app.qinbly.teste"
        minSdk = 26
        targetSdk = 35
        // O CI manda o número da execução: cada APK novo tem versionCode maior, então o Android sempre aceita como atualização.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "sonora-0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // Chave própria do SONORA (arquivo sonora.jks na raiz): todo APK sai com a mesma assinatura,
    // por isso o Android aceita atualizar por cima e o Google reconhece o app.
    signingConfigs {
        create("sonora") {
            storeFile = rootProject.file("sonora.jks")
            storePassword = "sonora-app"
            keyAlias = "sonora"
            keyPassword = "sonora-app"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("sonora") }
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
}
