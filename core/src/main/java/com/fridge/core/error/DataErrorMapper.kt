package com.fridge.core.error

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException

/**
 * Room/SQLite 异常的统一翻译规则。
 *
 * 约束名、表名和 SQL 不直接暴露给用户；业务校验异常保留 Repository 给出的中文，
 * 页面只需要决定“兜底文案”和“冲突文案”的措辞。
 */
fun Throwable.toDataMessage(
    fallback: String,
    conflictMessage: String,
    databaseMessage: String,
    allowedStatePrefixes: List<String> = emptyList(),
): String = when (this) {
    is IllegalArgumentException ->
        message?.takeIf { it.isNotBlank() } ?: fallback
    is NoSuchElementException ->
        message?.takeIf { it.isNotBlank() } ?: fallback
    is SQLiteConstraintException -> conflictMessage
    is SQLiteException -> databaseMessage
    is IllegalStateException ->
        message?.takeIf { text ->
            allowedStatePrefixes.any { prefix -> text.startsWith(prefix) }
        } ?: fallback
    else -> fallback
}
