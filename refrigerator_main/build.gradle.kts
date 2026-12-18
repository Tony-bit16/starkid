import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fridge.main"
    compileSdk = 36
    // 本机只安装了 Android 36.1 平台；使用 minor 版本避免额外下载 platform 36。
    compileSdkMinor = 1
    // AGP 默认查找 Build Tools 35.0.0，本机仅安装 36.0.0/36.1.0，显式锁定。
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.fridge.main"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // Release 测试包：用本机 debug keystore 签名，便于直接安装到真机/模拟器验收；
            // 正式发布时替换为生产 keystore（keystore 文件不入库）。
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // UI 层用 java.time 计算保质期；minSdk 24 需要核心库脱糖。
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ksp {
    // 导出 Room schema，后续版本升级时可据生成文件编写 Migration 并做迁移测试。
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // 共享主题、日期口径、权限判断与基础资源。
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // 在线菜谱：Retrofit 负责接口声明，OkHttp 负责连接/超时，Scalars 解析纯文本响应。
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.scalars)
    implementation(libs.okhttp)
    implementation(libs.gson)

    // 每日保质期巡检：PeriodicWorkRequest + CoroutineWorker。
    implementation(libs.androidx.work.runtime.ktx)

    // 设置持久化：Preferences DataStore，替代 SharedPreferences。
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
