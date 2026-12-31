plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val withBlackBox = rootProject.file("third_party/NewBlackbox/Bcore").exists()

android {
    namespace = "com.dualspace.curve"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dualspace.curve"
        minSdk = 26
        // ALEX5402/NewBlackbox targets API 28; targetSdk 35 enforces read-only DEX,
        // receiver export flags, FGS types, and BAL blocks that stall virtualized apps.
        targetSdk = 28
        versionCode = 2
        versionName = "1.0.1"
        buildConfigField("boolean", "BLACKBOX_ENABLED", withBlackBox.toString())

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    sourceSets {
        getByName("main") {
            if (withBlackBox) {
                java.srcDir("src/blackbox/java")
            } else {
                java.srcDir("src/standalone/java")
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
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = if (withBlackBox) JavaVersion.VERSION_21 else JavaVersion.VERSION_17
        targetCompatibility = if (withBlackBox) JavaVersion.VERSION_21 else JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = if (withBlackBox) "21" else "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    if (withBlackBox) {
        implementation(project(":Bcore"))
    }
}
