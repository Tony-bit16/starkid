import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fridge.dashboard"
    compileSdk = 36
    // 本机只安装了 Android 36.1 平台；使用 minor 版本避免额外下载 platform 36。
    compileSdkMinor = 1
    // AGP 默认查找 Build Tools 35.0.0，本机仅安装 36.0.0/36.1.0，显式锁定。
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.fridge.dashboard"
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
        // minSdk 24 使用 java.time 计算保质期，开启 desugaring。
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

dependencies {
    // 与主 App 共用主题、日期口径与基础资源；业务代码仍保持独立。
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // 看板图表：按约束固定使用 MPAndroidChart（JitPack 仓库已在 settings.gradle.kts 限定）。
    implementation(libs.mpandroidchart)

    // 与主 App 一致：API 24 上支持 java.time。
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
