plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.lembar"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.lembar"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // R8 + resource shrinking: APK kecil, kode tidak terpakai dibuang.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Ditandatangani dengan kunci debug agar APK release langsung bisa dipasang.
            // Ganti dengan keystore sendiri jika ingin dipublikasikan.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Sengaja TANPA dependency apa pun (tanpa AppCompat, Compose, Room, coroutines)
// supaya footprint RAM dan ukuran APK sekecil mungkin.
