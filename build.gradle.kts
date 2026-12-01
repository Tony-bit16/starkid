// 根构建脚本只声明插件版本，具体模块自行应用。
plugins {
    alias(libs.plugins.android.application) apply false
    // 共享 library 与 app 共用 AGP 版本，避免模块各自解析造成 classpath 冲突。
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
