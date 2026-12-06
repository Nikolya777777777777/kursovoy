import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

 
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun configValue(key: String): String? =
    providers.gradleProperty(key).orNull?.trim()?.takeIf { it.isNotEmpty() }
        ?: localProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

fun withTrailingSlash(url: String) = if (url.endsWith("/")) url else "$url/"

val debugApiBaseUrl = withTrailingSlash(configValue("voltpoint.apiBaseUrl") ?: "http://10.0.2.2:8000/")

 
val releaseApiBaseUrl = withTrailingSlash(configValue("voltpoint.releaseApiBaseUrl") ?: "https://api.voltpoint.invalid/")

require(debugApiBaseUrl.startsWith("http://") || debugApiBaseUrl.startsWith("https://")) {
    "voltpoint.apiBaseUrl має починатися з http:// або https://"
}
require(releaseApiBaseUrl.startsWith("https://")) {
    "voltpoint.releaseApiBaseUrl має використовувати HTTPS"
}

android {
    namespace = "com.voltpoint.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.voltpoint.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.3.0"
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {

        unitTests.isReturnDefaultValues = true
    }
    lint {
        abortOnError = true
        checkDependencies = false
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.osmdroid.android)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
