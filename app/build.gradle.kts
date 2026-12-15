import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Proxy base URL (public, not a secret; API keys live only in the proxy's environment).
 * Every build talks to the deployed proxy by default. Optional overrides in local.properties:
 * `terrarium.proxyBaseUrl` (release) and `terrarium.proxyBaseUrl.debug` (debug, e.g.
 * http://10.0.2.2:3000 for `vercel dev` on the dev machine), or env/Gradle property PROXY_BASE_URL.
 */
val defaultProxyUrl = "https://proxy-two-delta-99.vercel.app"
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val envProxyUrl: String? = System.getenv("PROXY_BASE_URL") ?: providers.gradleProperty("PROXY_BASE_URL").orNull
val releaseProxyUrl: String = (localProps.getProperty("terrarium.proxyBaseUrl") ?: envProxyUrl ?: defaultProxyUrl).trimEnd('/')
val debugProxyUrl: String = (localProps.getProperty("terrarium.proxyBaseUrl.debug") ?: envProxyUrl ?: defaultProxyUrl).trimEnd('/')

/**
 * Release signing from keystore.properties at the repo root (gitignored, never committed):
 * storeFile, storePassword, keyAlias, keyPassword. Without it, release builds fall back to the
 * debug key with a warning, so the build still works on any machine; such an APK is not for
 * the dApp Store.
 */
val keystoreProps: Properties? = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use { load(it) } }
}

android {
    namespace = "com.tobirama.terrarium"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tobirama.terrarium"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "PROXY_BASE_URL", "\"$debugProxyUrl\"")
        }
        release {
            buildConfigField("String", "PROXY_BASE_URL", "\"$releaseProxyUrl\"")
            signingConfig = if (keystoreProps != null) {
                signingConfigs.getByName("release")
            } else {
                logger.warn(
                    "WARNING: keystore.properties not found at the repo root. The release APK is signed " +
                        "with the DEBUG key. Do not upload it to the dApp Store.",
                )
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = true
            isShrinkResources = true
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
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.multimult)
    implementation(libs.seeker.connect)
    implementation(libs.seeker.connect.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.glance.appwidget)
    implementation(libs.work.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
