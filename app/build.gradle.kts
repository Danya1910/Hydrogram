import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.ksp)
    id("com.google.gms.google-services")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.example.hydrogram"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.hydrogram"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val properties = Properties()
        val propertiesFile = project.rootProject.file("local.properties")
        if (propertiesFile.exists()) {
            propertiesFile.inputStream().use { properties.load(it) }
        }

        // 3. Достаем значения
        val s3Key = properties.getProperty("yandex.s3.key") ?: ""
        val s3Secret = properties.getProperty("yandex.s3.secret") ?: ""

        // 4. Регистрируем строковые поля в BuildConfig
        buildConfigField("String", "S3_KEY", "\"$s3Key\"")
        buildConfigField("String", "S3_SECRET", "\"$s3Secret\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/INDEX.LIST"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {


    // Map
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.play.services.location)
    ksp(libs.androidx.room.compiler)

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:33.12.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.auth:google-auth-library-oauth2-http:1.23.0")

    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")

    implementation("com.amazonaws:aws-android-sdk-s3:2.73.0")

    //CameraX
    val cameraxVersion = "1.4.0" // Используйте актуальную стабильную версию
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-video:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    // Dagger Hilt
    implementation("com.google.dagger:hilt-android:2.56")
    implementation(libs.androidx.compose.ui.geometry)
    implementation(libs.androidx.compose.material.core)
    implementation(libs.androidx.media3.exoplayer)
    implementation("androidx.media3:media3-ui:1.5.1")
    ksp("com.google.dagger:hilt-compiler:2.56")
    implementation(libs.androidx.hilt.navigation.compose)

    implementation("com.auth0:java-jwt:4.4.0")

    implementation("com.github.lincollincol:compose-audiowaveform:1.1.2")

    // Haze
    implementation("dev.chrisbanes.haze:haze-materials:1.6.7")

    // UI
    implementation(libs.material)
    implementation(libs.coil.compose)
    implementation(libs.coil.network)
    implementation("io.coil-kt.coil3:coil-gif:3.0.0")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("androidx.navigation:navigation-compose:2.8.7")

    // AndroidX & Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Tests
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Добавляем принудительное разрешение версий
configurations.all {
    resolutionStrategy {
        force("org.jetbrains.kotlin:kotlin-stdlib:2.0.21")
        force("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.0.21")
        force("org.jetbrains.kotlin:kotlin-stdlib-jdk7:2.0.21")
        force("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
        force("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    }
}