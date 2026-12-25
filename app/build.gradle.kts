import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun readRawConfigProperty(name: String, defaultValue: String = ""): String {
    val gradleProp = providers.gradleProperty(name).orNull?.trim()
    return when {
        !gradleProp.isNullOrEmpty() -> gradleProp
        localProps.containsKey(name) -> localProps.getProperty(name)?.trim() ?: ""
        System.getenv(name) != null -> System.getenv(name)?.trim() ?: ""
        else -> defaultValue
    }
}

fun readConfigProperty(name: String, defaultValue: String = ""): String {
    return readRawConfigProperty(name, defaultValue)
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

val resolvedVersionCode: Int = (
    providers.gradleProperty("APP_VERSION_CODE").orNull
        ?: System.getenv("APP_VERSION_CODE")
        ?: "3"
    ).trim().toIntOrNull()?.coerceAtLeast(1) ?: 3

val resolvedVersionName: String = (
    providers.gradleProperty("APP_VERSION_NAME").orNull
        ?: System.getenv("APP_VERSION_NAME")
        ?: "1.2.0"
    ).trim().ifEmpty { "1.2.0" }

val customKeystorePath = readRawConfigProperty("SIGNING_KEYSTORE_PATH")
val customStorePassword = readRawConfigProperty("SIGNING_STORE_PASSWORD")
val customKeyAlias = readRawConfigProperty("SIGNING_KEY_ALIAS")
val customKeyPassword = readRawConfigProperty("SIGNING_KEY_PASSWORD")

android {
    namespace = "id.sakinah.taaruf"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.sakinah.taaruf"
        minSdk = 24
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField(
            "String",
            "CPANEL_API_URL",
            "\"${readConfigProperty("CPANEL_API_URL", "https://tokobukusahabatnabi.web-id.id/sakinah-api")}\""
        )
        buildConfigField("String", "SUPABASE_URL", "\"${readConfigProperty("SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${readConfigProperty("SUPABASE_ANON_KEY")}\"")
        buildConfigField(
            "String",
            "UPDATE_MANIFEST_URL",
            "\"${readConfigProperty("UPDATE_MANIFEST_URL", "https://github.com/reeennnooo/Taaruf-Sakinah/releases/latest/download/version.json")}\""
        )
        buildConfigField(
            "String",
            "UPDATE_GITHUB_API_URL",
            "\"${readConfigProperty("UPDATE_GITHUB_API_URL", "https://api.github.com/repos/reeennnooo/Taaruf-Sakinah/releases/latest")}\""
        )
        buildConfigField(
            "String",
            "PRIVACY_POLICY_URL",
            "\"${readConfigProperty("PRIVACY_POLICY_URL", "https://tokobukusahabatnabi.web-id.id/sakinah-legal/privacy-policy.html")}\""
        )
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("boolean", "IS_PLAY_STORE_BUILD", "false")
            buildConfigField("boolean", "ENABLE_MIDTRANS_IN_APP", "true")
            buildConfigField(
                "String",
                "APP_SHARE_DOWNLOAD_URL",
                "\"https://github.com/reeennnooo/Taaruf-Sakinah/releases/latest/download/Sakinah-latest.apk\""
            )
        }
        create("playstore") {
            dimension = "distribution"
            buildConfigField("boolean", "IS_PLAY_STORE_BUILD", "true")
            buildConfigField("boolean", "ENABLE_MIDTRANS_IN_APP", "false")
            buildConfigField(
                "String",
                "APP_SHARE_DOWNLOAD_URL",
                "\"https://play.google.com/store/apps/details?id=id.sakinah.taaruf\""
            )
        }
    }

    signingConfigs {
        create("sakinahStable") {
            if (customKeystorePath.isNotBlank() && file(customKeystorePath).exists()) {
                storeFile = file(customKeystorePath)
                storePassword = customStorePassword
                keyAlias = customKeyAlias
                keyPassword = customKeyPassword
            } else {
                storeFile = file("signing/sakinah-update.keystore")
                storePassword = "sakinah-update-2026"
                keyAlias = "sakinah-update"
                keyPassword = "sakinah-update-2026"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("sakinahStable")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sakinahStable")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.browser:browser:1.8.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Supabase Kotlin SDK (gotrue-kt, postgrest-kt, realtime-kt, functions-kt)
    implementation(platform("io.github.jan-tennert.supabase:bom:2.6.1"))
    implementation("io.github.jan-tennert.supabase:gotrue-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:realtime-kt")
    implementation("io.github.jan-tennert.supabase:functions-kt")

    // Ktor OkHttp engine (mendukung HTTP dan WebSocket Realtime di Android)
    implementation("io.ktor:ktor-client-okhttp:2.3.12")

    // Kotlinx Serialization, Coroutines & Datetime
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
