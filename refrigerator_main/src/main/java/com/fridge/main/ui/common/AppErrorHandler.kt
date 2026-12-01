package com.fridge.main.ui.common

import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import com.fridge.core.error.AppErrorReporter
import com.fridge.core.R as CoreR

/**
 * 主 App 对共享错误总线的薄封装。
 *
 * 消息流与上报实现位于 `:core`，看板也可以复用；本文件只保留
 * NavController 的安全跳转扩展，集中处理路由异常，避免页面各自 try/catch。
 */
object AppErrorHandler {
    val messages = AppErrorReporter.messages

    fun report(message: String, throwable: Throwable? = null) {
        AppErrorReporter.report(message, throwable)
    }
}

/** 安全跳转：路由不存在或 NavController 状态非法时提示，不让 App 闪退。 */
fun NavHostController.safeNavigate(
    route: String,
    builder: NavOptionsBuilder.() -> Unit = {},
) {
    try {
        navigate(route, builder)
    } catch (error: IllegalArgumentException) {
        AppErrorReporter.report(context.getString(CoreR.string.error_page_open), error)
    } catch (error: IllegalStateException) {
        AppErrorReporter.report(context.getString(CoreR.string.error_page_unavailable), error)
    }
}

/** 安全返回；返回栈异常时保留当前页并提示。 */
fun NavHostController.safePopBackStack() {
    try {
        popBackStack()
    } catch (error: IllegalStateException) {
        AppErrorReporter.report(context.getString(CoreR.string.error_back_failed), error)
    }
}

/** 安全导航返回；用于顶部“返回”按钮。 */
fun NavHostController.safeNavigateUp() {
    try {
        navigateUp()
    } catch (error: IllegalStateException) {
        AppErrorReporter.report(context.getString(CoreR.string.error_back_failed), error)
    }
}
