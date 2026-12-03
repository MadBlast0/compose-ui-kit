import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release settings come from the environment (GitHub Actions) or, locally, from keystore.properties at the project
// root. Neither is in the repository.
val localRelease = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}

fun releaseSetting(name: String): String? = providers.environmentVariable(name).orNull ?: localRelease.getProperty(name)

val appVersion: String = releaseSetting("RELEASE_TAG")?.removePrefix("v") ?: libs.versions.app.get()

/** Always rises: 1.1.0-beta is below 1.1.0, and beta.2 is above beta. Android refuses an update whose code is not higher. */
fun versionCodeOf(version: String): Int {
    val match = requireNotNull(Regex("""(\d+)\.(\d+)(?:\.(\d+))?(?:-[A-Za-z]+\.?(\d+)?)?""").matchEntire(version)) {
        "Not a version: $version"
    }
    val (major, minor, patch, build) = match.destructured
    val stage = if ('-' in version) (build.toIntOrNull() ?: 0) + 1 else 99
    return major.toInt() * 1_000_000 + minor.toInt() * 10_000 + (patch.toIntOrNull() ?: 0) * 100 + stage
}

android {
    namespace = "com.example.catalog"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.catalog"
        // The design system's glass needs Android 13.
        minSdk = 33
        targetSdk = 37
        versionCode = versionCodeOf(appVersion)
        versionName = appVersion
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        create("release") {
            releaseSetting("SIGNING_KEYSTORE_PATH")?.let { storeFile = rootProject.file(it) }
            storePassword = releaseSetting("SIGNING_STORE_PASSWORD")
            keyAlias = releaseSetting("SIGNING_KEY_ALIAS")
            keyPassword = releaseSetting("SIGNING_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            // One key for every release is what lets a new version install over the old one. Without a key set up,
            // a local release build is signed with the debug key so it still installs.
            signingConfig = signingConfigs.getByName(
                if (releaseSetting("SIGNING_KEYSTORE_PATH") != null) "release" else "debug",
            )
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    // Temporary pictures for the catalog, kept outside the module so they are easy to remove: delete the
    // temporary folder at the project root and this block.
    sourceSets {
        getByName("main").res.directories.add("../temporary/res")
    }
}

dependencies {
    implementation(project(":designsystem"))
    implementation(libs.androidx.activity.compose)
}
