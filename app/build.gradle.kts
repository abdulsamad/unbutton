import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The version is set only in gradle.properties. versionCode is derived: 1.2.3 becomes 10203.
val appVersionName: String = providers.gradleProperty("VERSION_NAME").get()
val appVersionCode: Int = run {
    val parts = appVersionName.split('.').map { it.toIntOrNull() }
    require(parts.size == 3 && parts.all { it != null && it in 0..99 }) {
        "VERSION_NAME must be MAJOR.MINOR.PATCH with each part 0-99, got '$appVersionName'"
    }
    parts[0]!! * 10_000 + parts[1]!! * 100 + parts[2]!!
}

// The release key lives outside the repo. See docs/RELEASING.md.
val signingEnvFile = File(System.getProperty("user.home"), ".android/keystores/unbutton/signing.env")
val releaseSigning: Map<String, String?> = run {
    val env = Properties()
    if (signingEnvFile.isFile) signingEnvFile.inputStream().use { env.load(it) }
    listOf("KEYSTORE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").associateWith {
        env.getProperty("UNBUTTON_RELEASE_$it")?.trim()?.takeIf(String::isNotEmpty)
    }
}
val canSignRelease = releaseSigning.values.all { it != null }

android {
    namespace = "dev.abdulsamad.unbutton"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "dev.abdulsamad.unbutton"
        minSdk = 28
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = file(releaseSigning.getValue("KEYSTORE")!!)
                storePassword = releaseSigning.getValue("STORE_PASSWORD")
                keyAlias = releaseSigning.getValue("KEY_ALIAS")
                keyPassword = releaseSigning.getValue("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (canSignRelease) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Fail rather than produce an unsigned release that someone might publish by mistake.
val signingError = "Release signing is not configured in $signingEnvFile. See docs/RELEASING.md."
val canSign = canSignRelease
tasks.matching { it.name == "packageRelease" }.configureEach {
    doFirst {
        if (!canSign) throw GradleException(signingError)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")

    testImplementation("junit:junit:4.13.2")
}
