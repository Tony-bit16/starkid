package com.fridge.dashboard.data.export

import android.content.Context
import androidx.core.content.FileProvider
import com.fridge.core.io.DownloadFiles
import com.fridge.dashboard.data.model.DashboardIngredient
import com.fridge.dashboard.domain.export.DashboardCsvFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 导出成功后返回给 UI 的信息。contentUri 已带 FileProvider 读权限。 */
data class CsvExportFile(
    val fileName: String,
    val displayPath: String,
    val contentUri: String,
)

/** 导出失败类型，ViewModel 会映射成用户可行动的字符串资源 id。 */
sealed class CsvExportException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    class Permission(cause: Throwable? = null) :
        CsvExportException("没有写入下载目录的权限", cause)

    class StorageFull(cause: Throwable? = null) :
        CsvExportException("存储空间不足", cause)

    class Write(cause: Throwable? = null) :
        CsvExportException("CSV 文件写入失败", cause)
}

/** 导出契约，便于后续替换为 SAF 或测试实现。 */
interface DashboardCsvExporter {
    suspend fun export(ingredients: List<DashboardIngredient>): Result<CsvExportFile>
}

/**
 * 食材 CSV 导出器。
 *
 * 流程：
 * 1. 通过 core [DownloadFiles] 在 cacheDir/exports 生成一份 CSV，交给 FileProvider 供“打开文件”使用；
 * 2. 再通过 [DownloadFiles.publishToDownloads] 写入公共 Downloads/Fridge
 *    （Android 10+ MediaStore 免权限；7-9 需已授予 WRITE 权限）；
 * 3. 任一步失败都清理缓存文件并返回可读错误分类。
 */
class AndroidDashboardCsvExporter(
    context: Context,
) : DashboardCsvExporter {

    private val appContext = context.applicationContext

    override suspend fun export(
        ingredients: List<DashboardIngredient>,
    ): Result<CsvExportFile> = withContext(Dispatchers.IO) {
        var cacheFile: File? = null
        try {
            val fileName = DashboardCsvFormatter.FILE_PREFIX +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".csv"
            val csvBytes = DashboardCsvFormatter.format(ingredients).toByteArray(Charsets.UTF_8)

            cacheFile = DownloadFiles.writeCacheFile(appContext, "exports", fileName, csvBytes)

            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                cacheFile,
            )

            val displayPath = DownloadFiles.publishToDownloads(
                context = appContext,
                fileName = fileName,
                mimeType = DownloadFiles.MIME_CSV,
                bytes = csvBytes,
            )
            Result.success(
                CsvExportFile(
                    fileName = fileName,
                    displayPath = displayPath,
                    contentUri = uri.toString(),
                ),
            )
        } catch (error: SecurityException) {
            cacheFile?.delete()
            Result.failure(CsvExportException.Permission(error))
        } catch (error: IOException) {
            cacheFile?.delete()
            val message = error.message.orEmpty()
            val isStorageFull = message.contains("ENOSPC", ignoreCase = true) ||
                message.contains("No space left", ignoreCase = true) ||
                message.contains("space", ignoreCase = true)
            val isPermissionDenied = message.contains("EACCES", ignoreCase = true) ||
                message.contains("Permission denied", ignoreCase = true)
            Result.failure(
                when {
                    isPermissionDenied -> CsvExportException.Permission(error)
                    isStorageFull -> CsvExportException.StorageFull(error)
                    else -> CsvExportException.Write(error)
                },
            )
        } catch (error: Throwable) {
            cacheFile?.delete()
            Result.failure(CsvExportException.Write(error))
        }
    }
}
