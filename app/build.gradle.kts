plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.vibe.soundmeter"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.vibe.soundmeter"
        minSdk = 26
        targetSdk = 34
        versionCode = 4
        versionName = "2.2.0"
    }

    signingConfigs {
        create("release") {
            val keystore = rootProject.file("release.keystore")
            if (keystore.exists()) {
                storeFile = keystore
                storePassword = System.getenv("KS_STORE_PASSWORD") ?: "soundmeter123"
                keyAlias = "soundmeter"
                keyPassword = System.getenv("KS_KEY_PASSWORD") ?: "soundmeter123"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (rootProject.file("release.keystore").exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    testImplementation("junit:junit:4.13.2")
}
