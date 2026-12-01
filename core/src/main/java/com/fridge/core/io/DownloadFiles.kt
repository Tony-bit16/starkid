package com.fridge.core.io

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.fridge.core.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 公共目录文件操作统一工具。
 *
 * 导出类功能（CSV 等）在两个 App 中共用同一套写入与打开逻辑：
 * 1. 私有缓存文件：交给 FileProvider 供“打开文件”使用；
 * 2. 公共下载目录：Android 10+ 走 MediaStore（无需存储权限），7-9 走传统路径 + 媒体扫描；
 * 3. 打开文件：先探测是否存在查看器，避免弹出空的系统选择器。
 * 所有调用都应由调用方放在 IO 协程中执行。
 */
object DownloadFiles {

    /** 公共下载目录下两个 App 统一的子目录名。 */
    const val PUBLIC_SUBDIR = "Fridge"

    /** CSV 文件的 MIME 类型，写入与打开时保持一致。 */
    const val MIME_CSV = "text/csv"

    /**
     * 把字节写入 App 私有缓存子目录，返回缓存文件。
     *
     * 缓存文件生命周期跟随 App cacheDir，系统空间紧张时会自动清理；
     * 导出失败时调用方应自行删除，避免残留半成品。
     */
    fun writeCacheFile(
        context: Context,
        subDir: String,
        fileName: String,
        bytes: ByteArray,
    ): File {
        val dir = File(context.cacheDir, subDir).apply {
            if (!exists() && !mkdirs()) {
                throw IOException("无法创建导出缓存目录")
            }
        }
        return File(dir, fileName).apply { writeBytes(bytes) }
    }

    /**
     * 写入系统公共下载目录，返回给用户看的位置文案（来自资源 [R.string.file_downloads_path]）。
     *
     * Android 10+ 通过 MediaStore 写入 `Downloads/Fridge`，不需要存储权限；
     * Android 7-9 需要调用方已取得 WRITE_EXTERNAL_STORAGE 后再调用。
     * 写入失败会抛出 [IOException] / [SecurityException]，由调用方映射为用户提示。
     */
    fun publishToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishWithMediaStore(context, fileName, mimeType, bytes)
        } else {
            publishLegacy(context, fileName, mimeType, bytes)
        }
        return context.getString(R.string.file_downloads_path, fileName)
    }

    /**
     * 用系统查看器打开 content uri。
     *
     * @return true 表示已成功拉起查看器；false 表示没有可用查看器或拉起失败，
     * 调用方应降级为友好提示而不是崩溃。
     */
    fun openContentUri(
        context: Context,
        uriString: String,
        mimeType: String,
        chooserTitle: String,
    ): Boolean {
        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriString), mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // chooser 本身总能启动；先确认真的有查看器，避免显示空的系统选择器。
            if (viewIntent.resolveActivity(context.packageManager) == null) {
                false
            } else {
                context.startActivity(
                    Intent.createChooser(viewIntent, chooserTitle).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                )
                true
            }
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Android 10+：MediaStore 写入，IS_PENDING 保证写入期间不被其他 App 读到半成品。 */
    private fun publishWithMediaStore(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_SUBDIR",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建下载文件")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: throw IOException("无法打开下载文件")
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null,
            )
        } catch (error: Throwable) {
            // 失败时删除半成品，避免公共目录残留空文件。
            resolver.delete(uri, null, null)
            throw error
        }
    }

    /** Android 7-9：直接写公共下载目录并触发媒体扫描，让文件管理器立即可见。 */
    @Suppress("DEPRECATION")
    private fun publishLegacy(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ) {
        val downloads = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS,
        )
        val dir = File(downloads, PUBLIC_SUBDIR)
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("无法创建公共下载目录")
        }

        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(file.absolutePath),
            arrayOf(mimeType),
            null,
        )
    }
}
