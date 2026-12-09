import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// 读取本地 local.properties（不提交至 Git），缺失时提供安全默认值保证编译通过
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun localProp(key: String, defaultValue: String): String {
    return localProps.getProperty(key, defaultValue).replace("\"", "\\\"")
}

android {
    namespace = "com.skywhisper.weather"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.skywhisper.weather"
        minSdk = 26
        // 目标测试环境为 Android 11.0 (API 30)
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "QWEATHER_API_KEY", "\"${localProp("QWEATHER_API_KEY", "")}\"")
        buildConfigField("String", "QWEATHER_API_HOST", "\"${localProp("QWEATHER_API_HOST", "devapi.qweather.com")}\"")
        buildConfigField("String", "QWEATHER_GEO_HOST", "\"${localProp("QWEATHER_GEO_HOST", "geoapi.qweather.com")}\"")
        buildConfigField("String", "BACKEND_BASE_URL", "\"${localProp("BACKEND_BASE_URL", "http://10.0.2.2:8000")}\"")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Room (SQLite 本地离线缓存 - 成员 B)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Retrofit + OkHttp + Gson (网络请求 - 成员 B & C)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    // Coil (实景图片加载)
    implementation(libs.coil.compose)

    // DataStore & WorkManager (登录态存储 & 后台预警)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
}
