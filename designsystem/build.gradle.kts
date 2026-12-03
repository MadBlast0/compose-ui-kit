plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.designsystem"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Glass refraction needs Android 13 (runtime shaders).
        minSdk = 33
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    // `api`: the artwork components take Coil models, so Coil is part of this module's surface.
    api(libs.coil.compose)
    // Reads the dominant colours of artwork.
    implementation(libs.androidx.palette)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
