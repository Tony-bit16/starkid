package com.fridge.dashboard.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fridge.dashboard.DashboardApplication
import com.fridge.dashboard.data.export.AndroidDashboardCsvExporter
import com.fridge.dashboard.data.export.CsvExportException
import com.fridge.dashboard.data.export.DashboardCsvExporter
import com.fridge.dashboard.data.model.DashboardIngredient
import com.fridge.dashboard.R
import com.fridge.dashboard.data.model.toDashboardUserMessageRes
import com.fridge.dashboard.data.repository.DashboardRepository
import com.fridge.dashboard.domain.stats.DashboardStatsCalculator
import com.fridge.dashboard.ui.model.DashboardExportResult
import com.fridge.dashboard.ui.model.DashboardExportUiState
import com.fridge.dashboard.ui.model.DashboardHomeContent
import com.fridge.dashboard.ui.model.DashboardUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 看板主页 ViewModel。
 *
 * 订阅 [DashboardRepository.observeIngredients]：首次订阅立即查询一次，之后主 App
 * 的 Room 写入会通过 Provider 的 `notifyChange` 推送过来，看板无需手动重试。
 * 查询在客户端内切到 IO 线程，统计在 [Dispatchers.Default] 计算；
 * 页面只消费 Loading / Empty / Error / Success 四态。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardHomeViewModel(
    private val repository: DashboardRepository,
    private val exporter: DashboardCsvExporter,
) : ViewModel() {

    private val retrySignal = MutableStateFlow(0)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _exportState = MutableStateFlow(DashboardExportUiState())
    val exportState = _exportState.asStateFlow()

    val state = retrySignal
        .flatMapLatest {
            repository.observeIngredients()
                .map { result ->
                    // 结果到达后至少让手动刷新进度可见一小段时间，避免“刚点就结束”。
                    if (_isRefreshing.value) delay(MIN_REFRESH_MS)
                    _isRefreshing.value = false
                    result.toUiState()
                }
                // 手动刷新时保留当前卡片/图表，只显示顶部进度；首次加载/错误重试才切全屏 Loading。
                .onStart { if (!_isRefreshing.value) emit(DashboardUiState.Loading) }
                .catch { error ->
                    if (_isRefreshing.value) delay(MIN_REFRESH_MS)
                    _isRefreshing.value = false
                    emit(
                        DashboardUiState.Error(
                            titleRes = R.string.dashboard_read_failed,
                            messageRes = error.toDashboardUserMessageRes(),
                        ),
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading,
        )

    /** 把 Provider 查询结果聚合为页面四态；统计计算离开主线程。 */
    private suspend fun Result<List<DashboardIngredient>>.toUiState(): DashboardUiState = fold(
        onSuccess = { ingredients ->
            if (ingredients.isEmpty()) {
                DashboardUiState.Empty
            } else {
                val stats = withContext(Dispatchers.Default) {
                    DashboardStatsCalculator.calculate(ingredients)
                }
                DashboardUiState.Success(
                    DashboardHomeContent(
                        stats = stats,
                        ingredients = ingredients,
                    ),
                )
            }
        },
        onFailure = { error ->
            DashboardUiState.Error(
                titleRes = R.string.dashboard_read_failed,
                messageRes = error.toDashboardUserMessageRes(),
            )
        },
    )

    /**
     * 手动刷新：清空缓存并重新订阅。
     *
     * 强制走 Provider 查询，确保统计卡、饼图和趋势图都基于最新数据。
     */
    fun refresh() {
        if (_isRefreshing.value) return
        repository.invalidateCache()
        _isRefreshing.value = true
        retrySignal.update { it + 1 }
    }

    /** 错误页的重试同样绕过缓存，避免反复读到同一个失败快照。 */
    fun retry() {
        repository.invalidateCache()
        retrySignal.update { it + 1 }
    }

    /**
     * 导出最新全量食材。
     *
     * 导出前重新查询 Provider，避免页面上的统计/明细已经过期；
     * 查询与写文件都在 IO 线程，UI 只观察 isExporting/result。
     */
    fun exportCsv() {
        if (_exportState.value.isExporting) return
        _exportState.value = DashboardExportUiState(isExporting = true)

        viewModelScope.launch {
            val result = repository.loadIngredients(forceRefresh = true).fold(
                onSuccess = { ingredients ->
                    if (ingredients.isEmpty()) {
                        DashboardExportResult.Failure(R.string.dashboard_export_empty)
                    } else {
                        exporter.export(ingredients).fold(
                            onSuccess = { file ->
                                DashboardExportResult.Success(
                                    fileName = file.fileName,
                                    displayPath = file.displayPath,
                                    contentUri = file.contentUri,
                                )
                            },
                            onFailure = { error ->
                                DashboardExportResult.Failure(error.toExportMessageRes())
                            },
                        )
                    }
                },
                onFailure = { error ->
                    DashboardExportResult.Failure(error.toDashboardUserMessageRes())
                },
            )
            _exportState.value = DashboardExportUiState(
                isExporting = false,
                result = result,
            )
        }
    }

    fun clearExportResult() {
        _exportState.update { it.copy(result = null) }
    }

    /** 导出错误映射为用户提示的字符串资源 id，文案统一收敛在 strings.xml。 */
    @androidx.annotation.StringRes
    private fun Throwable.toExportMessageRes(): Int = when (this) {
        is CsvExportException.Permission -> R.string.dashboard_export_perm_denied
        is CsvExportException.StorageFull -> R.string.dashboard_export_storage_full
        is CsvExportException.Write -> R.string.dashboard_export_write_failed
        else -> toDashboardUserMessageRes()
    }

    companion object {
        /** 手动刷新的最短进度展示时间，避免本地 Provider 查询过快导致没有反馈。 */
        private const val MIN_REFRESH_MS = 450L

        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext as DashboardApplication
                DashboardHomeViewModel(
                    // Application 级 Repository 让 60 秒缓存在 Activity 重建后仍然有效。
                    repository = app.dashboardRepository,
                    exporter = AndroidDashboardCsvExporter(context.applicationContext),
                )
            }
        }
    }
}
