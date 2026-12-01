package com.fridge.core.error

import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 全局 UI 错误总线。
 *
 * 数据层异常仍应映射成页面状态；这里只接收“页面级可恢复异常”
 * （导航失败、导出打开失败等），由各 App 根 Scaffold 的 SnackbarHost 展示。
 */
object AppErrorReporter {

    private const val TAG = "FridgeError"

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /** 根页面收集该 Flow，统一展示 Snackbar。 */
    val messages = _messages.asSharedFlow()

    fun report(message: String, throwable: Throwable? = null) {
        Log.w(TAG, message, throwable)
        _messages.tryEmit(message)
    }
}
