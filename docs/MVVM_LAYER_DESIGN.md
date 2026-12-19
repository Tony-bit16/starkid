# MVVM 全链路分层设计

> 第二轮定义结构与接口；第四轮实现食材模块，第五轮实现菜谱模块，第六轮实现在线菜谱搜索，
> 第七轮实现食材匹配推荐，第八轮实现保质期提醒，第九轮完成全链路联调，
> 第十轮打通看板 ContentProvider 数据通道，第十一轮完成看板库存统计与分类饼图，
> 第十二轮完成 CSV 导出，第十三轮完成视觉/同步/异常打磨，第十四轮新增设置页与 DataStore。
> 食材/本地菜谱各 3 个 ViewModel、在线菜谱 2 个、设置 1 个、看板 1 个 ViewModel，
> `SettingsRepository`、`RecipeMatcher`、`ExpiryCalculator`、`DashboardStatsCalculator`
> 与 WorkManager 提醒链路均已落地。
> 本文保留目标契约，实际实现以 `com.fridge.main` / `com.fridge.dashboard` 源码为准。

## 1. 分层与依赖方向

```text
Compose Screen
   │  collectAsStateWithLifecycle()
   ▼
ViewModel
   ├─ StateFlow<UiState> + 一次性事件
   ├──────────────────────────┐
   ▼                          ▼
Repository（接口/实现）     Domain（纯算法）
   │  业务校验 / 事务 /       │  RecipeMatcher：匹配等级/缺少食材
   │  时间计算 / 错误映射      │  ExpiryCalculator：到期日/0..3 天
   ├─────────────────────────┐
   ▼                         ▼
DAO（Room）              Remote API（Retrofit/OkHttp）
   │  Flow / suspend         │  suspend + NetworkResult
   ▼                         ▼
SQLite（fridge.db）      HowToCook / jsDelivr（HTTPS）

WorkManager ──► ExpiryCheckWorker ──► SettingsRepository.settings
                     │                 ├─ IngredientRepository.getAllIngredients() → DAO
                     │                 └─ ExpiryCalculator(warningDays)
                     └─ ExpiryNotifications（渠道/合并通知）
SettingsViewModel ──► SettingsRepository（DataStore）──► ExpiryReminderScheduler.reschedule()
```

硬规则：

1. 依赖只能向下：UI → ViewModel → Repository → DAO/Remote；Domain 只被 ViewModel
   调用。DAO 不引用 Repository，Repository 不引用 ViewModel，Entity 不引用 UI 模型。
2. Composable 不直接调用 DAO/Repository，不持有 `Context` 做数据库/网络操作。
3. ViewModel 不持有 `Activity`/`Fragment`/`View`，只依赖 Repository 与
   `SavedStateHandle`。
4. 主线程不做 IO：Room 的 `suspend`/`Flow` 由 Room 执行器调度；Retrofit 调用统一经
   `safeApiCall` 切到 `Dispatchers.IO`；CSV、文件、ContentResolver 查询显式
   `withContext(Dispatchers.IO)`。
5. 匹配是纯 CPU 计算：ViewModel 在 `Dispatchers.Default` 调用 `RecipeMatcher`，不放进
   Repository，也不依赖 Android/Room 类型。
6. 网络异常不穿透到 UI：`BaseRemoteDataSource` 统一转换成 `NetworkResult.Failure`，
   ViewModel 只接收中文文案。
7. 一次性事件（导航、Snackbar）用 `Channel`/`SharedFlow`，不塞进 `UiState`，
   避免旋转屏幕后重复弹窗/重复跳转；在线页的“网络失败弹窗”由 `errorDialogMessage`
   状态位 + `dismissErrorDialog()` 消费，不做成一次性 Flow。

## 2. 目标目录

```text
com.fridge.main/
├─ domain/
│  ├─ matching/
│  │  └─ RecipeMatcher.kt          # 纯 Kotlin 匹配算法（无 Android/Room 依赖）
│  ├─ expiry/
│  │  └─ ExpiryCalculator.kt       # 到期日/剩余天数/0..3 天临期
│  └─ stats/
│     └─ DashboardStatsCalculator.kt # 看板总数/临期/过期/分类统计
├─ data/
│  ├─ local/
│  │  ├─ FridgeDatabase.kt
│  │  ├─ dao/
│  │  │  ├─ IngredientDao.kt
│  │  │  ├─ IngredientTypeDao.kt
│  │  │  └─ RecipeDao.kt
│  │  ├─ entity/
│  │  │  ├─ Ingredient.kt
│  │  │  ├─ IngredientType.kt
│  │  │  ├─ Recipe.kt
│  │  │  └─ RecipeIngredient.kt
│  │  └─ relation/
│  │     ├─ IngredientWithType.kt
│  │     ├─ RecipeIngredientWithType.kt
│  │     └─ RecipeWithIngredients.kt
│  ├─ remote/
│  │  ├─ NetworkResult.kt              # Success/Failure、BaseRemoteDataSource
│  │  └─ recipe/
│  │     ├─ RecipeApi.kt
│  │     ├─ RecipeApiClient.kt
│  │     ├─ ChineseRecipeIndex.kt
│  │     ├─ ChineseRecipeMarkdownParser.kt
│  │     ├─ MealMapper.kt              # OnlineRecipe → RecipeDraft 保存映射
│  │     └─ OnlineRecipe.kt
│  ├─ repository/
│  │  ├─ IngredientRepository.kt      # 接口 + Draft 模型
│  │  ├─ DefaultIngredientRepository.kt
│  │  ├─ RecipeRepository.kt          # 接口 + Draft/Match 模型
│  │  ├─ DefaultRecipeRepository.kt
│  │  ├─ OnlineRecipeRepository.kt    # 在线搜索/详情/保存
│  │  └─ DefaultOnlineRecipeRepository.kt
│  └─ settings/
│     ├─ AppSettings.kt               # 提醒天数/时间/通知开关值对象
│     └─ SettingsRepository.kt        # Preferences DataStore 契约与实现
├─ notification/
│  └─ ExpiryNotifications.kt       # 渠道、合并通知、PendingIntent
├─ work/
│  ├─ ExpiryCheckWorker.kt         # 读取设置/库存并推送
│  └─ ExpiryReminderScheduler.kt   # 唯一周期任务；默认 09:00，可配置重排
├─ ui/
│  ├─ model/                          # UI 展示模型（Entity/Remote → UI 映射已落地）
│  ├─ viewmodel/                      # 9 个主 App ViewModel（食材/本地菜谱/在线菜谱/设置）
│  ├─ screens/                        # Compose 页面
│  ├─ components/
│  ├─ navigation/
│  └─ theme/
└─ FridgeApplication.kt
```

看板模块：

```text
com.fridge.dashboard/
├─ domain/
│  ├─ stats/DashboardStatsCalculator.kt # 库存统计（纯 Kotlin）
│  └─ export/DashboardCsvFormatter.kt    # CSV BOM/CRLF/转义（纯 Kotlin）
├─ data/
│  ├─ model/DashboardIngredient.kt
│  ├─ provider/IngredientProviderClient.kt
│  ├─ export/DashboardCsvExporter.kt     # MediaStore + FileProvider
│  └─ repository/DashboardRepository.kt
└─ ui/
   ├─ model/DashboardModels.kt
   ├─ screens/DashboardHomeViewModel.kt
   ├─ screens/DashboardHomeScreen.kt
   ├─ charts/DashboardCharts.kt
   └─ screens/DashboardExportScreen.kt
```

## 3. 各层职责

| 层 | 负责 | 不负责 |
| --- | --- | --- |
| Entity | 表结构、列名、主键、索引、外键 | 业务校验、单位换算、UI 文案 |
| DAO | 单表/关联查询、insert/update/delete、事务边界内的原子操作 | 多步业务编排、错误提示 |
| Relation | 用 `@Embedded` + `@Relation` 组装一对多/多对一结果 | 业务规则 |
| Repository | 组合多个 DAO、事务、校验、规范化、到期计算、异常映射 | 持有 UI 状态、导航、CPU 匹配 |
| Domain | 纯函数业务规则（`RecipeMatcher` 分级/排序） | 访问数据库/网络、持有 Context |
| ViewModel | 把 Repository 的 Flow/suspend 转成 `StateFlow<UiState>`；处理用户事件；在 `Dispatchers.Default` 调用 Domain | 直接拼 SQL、持有 Context |
| Worker / Scheduler | WorkManager 后台调度、一次性读取 Repository、调用通知层；权限不可用时安全降级 | 持有 Activity/ViewModel、直接改 UI |
| Screen | 渲染状态、发事件、导航 | 直接访问数据库、做业务计算 |

### 3.1 Entity ↔ UI 模型

UI 不直接使用 Room Entity，原因：

- Entity 字段是数据库口径，UI 需要格式化后的字符串/状态枚举。
- 避免数据库字段变更直接破坏 Compose 预览与测试。
- 匹配结果、剩余天数等是派生数据，不应塞回 Entity。

映射示例（后续实现）：

```kotlin
data class IngredientListItem(
    val id: Long,
    val name: String,
    val category: String,
    val quantityLabel: String,   // "2 个"
    val expiryLabel: String,     // "还剩 3 天"
    val status: FreshnessStatus,
)

fun Ingredient.toListItem(now: Long): IngredientListItem { ... }
```

## 4. DAO 契约

### 4.1 IngredientDao

```kotlin
@Dao
interface IngredientDao {
    fun observeAll(): Flow<List<Ingredient>>
    fun observeAllByExpiry(): Flow<List<Ingredient>>
    fun observeById(id: Long): Flow<Ingredient?>
    fun observeByName(keyword: String): Flow<List<Ingredient>>
    fun observeByType(typeId: Long): Flow<List<Ingredient>>
    fun observeExpiringBetween(from: Long, to: Long): Flow<List<Ingredient>>
    fun observeExpiringCount(from: Long, to: Long): Flow<Int>
    fun observeCount(): Flow<Int>

    suspend fun insert(ingredient: Ingredient): Long
    suspend fun update(ingredient: Ingredient)
    suspend fun delete(ingredient: Ingredient)
    suspend fun deleteById(id: Long)
}
```

约定：

- 查询返回 `Flow`，写入用 `suspend`；调用方不得在主线程 `collect` 之外做阻塞。
- 到期表达式统一 `stored_at + shelf_life_days * 86400000`。
- DAO 不做“名称规范化”，由 Repository 传入已规范化的 `typeId`。

### 4.2 IngredientTypeDao

```kotlin
@Dao
interface IngredientTypeDao {
    fun observeAll(): Flow<List<IngredientType>>
    suspend fun findByNormalizedName(normalizedName: String): IngredientType?
    suspend fun findById(typeId: Long): IngredientType?
    suspend fun insert(type: IngredientType): Long
    suspend fun update(type: IngredientType)
    suspend fun delete(type: IngredientType)
}
```

### 4.3 RecipeDao

```kotlin
@Dao
interface RecipeDao {
    @Transaction
    fun observeAllWithIngredients(): Flow<List<RecipeWithIngredients>>

    @Transaction
    fun observeByIdWithIngredients(id: Long): Flow<RecipeWithIngredients?>

    @Transaction
    fun observeByNameWithIngredients(keyword: String): Flow<List<RecipeWithIngredients>>

    suspend fun insertRecipe(recipe: Recipe): Long
    suspend fun updateRecipe(recipe: Recipe)
    suspend fun deleteRecipe(recipe: Recipe)
    suspend fun insertRecipeIngredient(link: RecipeIngredient)
    suspend fun insertRecipeIngredients(links: List<RecipeIngredient>)
    suspend fun deleteIngredientsOfRecipe(recipeId: Long)
}
```

`@Transaction` 必须加在返回 `@Relation` 的方法上，保证主表与明细来自同一快照。

## 5. Repository 契约

### 5.1 IngredientRepository

实际文件：`data/repository/IngredientRepository.kt`

```kotlin
interface IngredientRepository {
    fun observeIngredients(): Flow<List<Ingredient>>
    fun observeIngredient(id: Long): Flow<Ingredient?>
    fun observeExpiring(withinDays: Int): Flow<List<Ingredient>>
    suspend fun addIngredient(draft: IngredientDraft): Result<Long>
    suspend fun updateIngredient(id: Long, draft: IngredientDraft): Result<Unit>
    suspend fun deleteIngredient(id: Long): Result<Unit>
    suspend fun getAllIngredients(): List<Ingredient>
}
```

`DefaultIngredientRepository` 已按以下要点实现：

1. `addIngredient` / `updateIngredient` 校验：
   - 名称、分类、单位 `trim()` 后非空；名称≤30、分类≤20、单位≤10；
   - `shelfLifeDays` 1–36500；
   - `quantity > 0` 且 ≤ 1,000,000；
   - `storedAt > 0` 且 `<= now`。
2. `normalize(name)` → `typeDao.findByNormalizedName()`；不存在则插入
   `IngredientType`，唯一索引冲突时回查（并发安全）。
3. 在 `db.withTransaction { ... }` 中完成“查/建品类 + 写库存”。
4. `storedAt` 统一由调用方传入；新增页默认为本地当天 00:00。
5. 错误以 `Result.failure(Throwable)` 返回，由 `IngredientError.toIngredientMessage()`
   映射成中文；不把 `SQLiteException` 直接抛给 UI。

### 5.2 RecipeRepository

实际文件：`data/repository/RecipeRepository.kt`

```kotlin
interface RecipeRepository {
    fun observeRecipes(): Flow<List<RecipeWithIngredients>>
    fun observeRecipe(id: Long): Flow<RecipeWithIngredients?>
    suspend fun saveRecipe(draft: RecipeDraft): Result<Long>
    suspend fun deleteRecipe(id: Long): Result<Unit>
}
```

实现要点（`saveRecipe` / `deleteRecipe` 已落地）：

1. `saveRecipe` 在事务中：
   - 校验菜名、步骤、每项食材名称/数量；
   - 解析/创建 `IngredientType`；
   - 新增时 `insertRecipe` + `insertRecipeIngredients`；
   - 编辑时 `updateRecipe` + `deleteIngredientsOfRecipe` + 重新插入；
   - 返回菜谱 id。
2. 匹配不在 Repository 中实现；ViewModel 组合 `observeRecipes()` 与
   `observeIngredients()` 后，在 `Dispatchers.Default` 调 `RecipeMatcher`。
3. 这样同一套规则同时服务列表推荐与详情高亮，避免 SQL 与 Kotlin 两套口径。

### 5.3 OnlineRecipeRepository

实际文件：`data/repository/OnlineRecipeRepository.kt`

```kotlin
interface OnlineRecipeRepository {
    suspend fun searchRecipes(keyword: String): NetworkResult<List<OnlineRecipe>>
    suspend fun getRecipe(mealId: String): NetworkResult<OnlineRecipe?>
    suspend fun saveToLocal(recipe: OnlineRecipe): Result<Long>
}
```

`DefaultOnlineRecipeRepository`：

1. 继承 `BaseRemoteDataSource`，所有请求经 `execute()` → `safeApiCall()` 统一超时/断网/HTTP/解析异常。
2. 关键词 `trim()` 后为空直接返回 `Success(emptyList())`，不发请求。
3. `searchRecipes` 调 `ChineseRecipeIndex.search()` 在随包索引 `chinese_recipes_index.json`（约 68 道）上做中文菜名/分类过滤，返回列表元数据且不解析详情；`getRecipe` 先按 `file` 字段读内置 `chinese_recipes/rNNNN.md`（12 道热门菜离线兜底），无内置副本再调 `RecipeApi.getRecipeMarkdown(path)` → `ChineseRecipeMarkdownParser.parse()`；异常经 `execute()` 映射为 `Failure`，结果为空由 ViewModel 转 `Empty`。
4. `saveToLocal` 调 `OnlineRecipe.toRecipeDraft()`（`MealMapper.kt`），再委托 `RecipeRepository.saveRecipe()`；保存复用本地校验与事务，成功后本地列表由 Room Flow 自动刷新。
5. `CancellationException` 必须重新抛出，避免协程取消被 `Result.failure` 吞掉。
6. 列表页只使用索引元数据，不解析详情；旧英文 DTO 与中文关键词翻译器已删除，Retrofit 只用 ScalarsConverter 返回 Markdown 字符串，Gson 仅解析本地 JSON 索引。

### 5.4 保质期提醒链路（非 ViewModel）

- `ExpiryReminderScheduler.ensureScheduled(context, settings)`：唯一周期任务 `ingredient_expiry_daily_check`，启动时 `KEEP`；通知关闭则取消。
- `reschedule(context, settings)`：设置变更时 `REPLACE`，按新的本地小时/分钟计算首次延迟；`cancel()` 取消任务。
- `ExpiryCheckWorker`：`CoroutineWorker` + `Dispatchers.IO`，读取 `SettingsRepository.settings.first()`，调用 `IngredientRepository.getAllIngredients()`，使用 `ExpiryCalculator.isExpiringSoon(warningDays)` 筛选，交给 `ExpiryNotifications`。
- `ExpiryNotifications`：创建 `expiry_reminder` 渠道、合并通知、`PendingIntent` 打开 `MainActivity`；`canPost()` 统一检查权限/总开关/渠道。
- 通知总开关关闭：取消任务并 `cancel()` 旧通知；权限拒绝：Worker 返回 `success`，不重试。
- 通知点击：`MainActivity` 信号 → `FridgeApp` 跳食材库。
- Worker 不直接持有 Activity/ViewModel，也不直接查 DAO。

### 5.5 看板数据通道

```kotlin
interface DashboardRepository {
    suspend fun loadIngredients(forceRefresh: Boolean = false): Result<List<DashboardIngredient>>
    fun observeIngredients(): Flow<Result<List<DashboardIngredient>>>
    fun invalidateCache()
}

interface DashboardIngredientSource {
    suspend fun loadIngredients(): Result<List<DashboardIngredient>>
    fun observeIngredientChanges(): Flow<Unit>
}

class IngredientProviderClient(
    private val context: Context,
) : DashboardIngredientSource {
    override suspend fun loadIngredients(): Result<List<DashboardIngredient>>
    override fun observeIngredientChanges(): Flow<Unit>
}
```

- `IngredientProviderClient` 先 `resolveContentProvider` 判断主 App 是否安装，再 `ContentResolver.query()`；不打开 `fridge.db`。
- `observeIngredientChanges()` 用 `callbackFlow + ContentObserver` 监听 Provider URI；只发变更信号，首次查询由 Repository 负责；`conflate()` 合并高频写入。
- Cursor 映射为 `DashboardIngredient`（id/typeId/name/category/storedAt/shelfLifeDays/quantity/unit/labels）。
- `query` 在 `Dispatchers.IO` 执行；`SecurityException` → 权限不足，`IllegalArgumentException` → 主 App 不可用，其他异常 → 查询失败。
- `DefaultDashboardRepository` 维护 60 秒进程内缓存（`System.nanoTime()`），`loadIngredients(forceRefresh=true)` 绕过；失败清缓存；`observeIngredients()` 先发缓存/查询，再订阅变更并强制刷新。
- `DashboardApplication` 持有进程级 Repository，Activity 重建仍复用缓存；统计由 `DashboardStatsCalculator` 在 Default 线程完成。
- 统计口径按库存条目数：`totalCount=ingredients.size`，`expiringCount` 为 0..3 天，`expiredCount` 为负数，分类按 count 降序；趋势为今天起 7 天按到期日聚合。
- CSV 导出见 5.6；导出页只展示字段/位置/权限说明，实际写文件由 ViewModel 触发。

### 5.6 看板 CSV 导出链路

```kotlin
interface DashboardCsvExporter {
    suspend fun export(
        fileName: String,
        csvContent: String,
    ): Result<CsvExportFile>
}

class AndroidDashboardCsvExporter(
    private val context: Context,
) : DashboardCsvExporter
```

- `DashboardCsvFormatter.format(ingredients)`：纯函数生成 UTF-8 BOM + CRLF 的 CSV；字段按 RFC 4180 转义。
- `AndroidDashboardCsvExporter`：每次先写 `cacheDir/exports`，再按系统版本发布到公共 Downloads；返回 `content://...fileprovider/exports/...` 供打开。
- ViewModel 只在 `Dispatchers.IO` 调用 export；成功后先发 `Success(file)`，再由 UI 弹窗打开。
- 失败类型：`Permission`、`StorageFull`、`Write`；ViewModel 转中文，统计状态不受影响。
- 旧系统权限申请属于 UI 层：API<=28 由 `DashboardApp` 请求 WRITE；API 29+ 不申请存储权限。

### 5.7 设置与 DataStore 链路

```kotlin
data class AppSettings(
    val reminderDays: Int = 3,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val notificationsEnabled: Boolean = true,
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings): AppSettings
}
```

- `DefaultSettingsRepository` 用 `preferencesDataStore("fridge_settings")`；key 为 `reminder_days/reminder_hour/reminder_minute/notifications_enabled`。
- `settings` 读取 `IOException` 时回退 `emptyPreferences()`；`update` 在 `Dispatchers.IO` 用 `edit` 原子写入，返回更新后的快照。
- `AppSettings.normalized()` 收敛天数 1..7、小时 0..23、分钟 0..59；所有入口（读取/写入/Worker）共用。
- 设置变更后 `SettingsViewModel` 调用 `ExpiryReminderScheduler.reschedule(settings)`；关闭通知时 `cancel()` 并清理旧通知。
- 页面只依赖 Repository，不直接接触 DataStore key；保存成功用 `message` 状态位 + Snackbar 消费一次。

## 6. ViewModel 契约

所有 ViewModel 暴露：

```kotlin
val uiState: StateFlow<UiState<T>>
val events: Flow<UiEvent>   // 或 Channel.receiveAsFlow()
```

`UiState` 使用现有 `Loading / Empty / Error / Success` 四态；
`Success(emptyList())` 与 `Empty` 的区别：前者是“查询成功但没有数据”，
后者是“没有可展示内容，需要引导”。本项目的列表页统一把空列表映射为 `Empty`。

### 6.1 IngredientListViewModel

```kotlin
data class IngredientListUiState(
    val query: String = "",
    val filter: IngredientFilter = IngredientFilter.ALL,
    val totalCount: Int = 0,
    val expiringCount: Int = 0,
    val items: List<IngredientListItem> = emptyList(),
)

sealed interface IngredientListEvent {
    data class OpenDetail(val id: Long) : IngredientListEvent
    data object OpenAdd : IngredientListEvent
    data class ShowMessage(val message: String) : IngredientListEvent
}

class IngredientListViewModel(
    private val repository: IngredientRepository,
) : ViewModel() {
    val uiState: StateFlow<UiState<IngredientListUiState>>
    fun onQueryChange(query: String)
    fun onFilterChange(filter: IngredientFilter)
    fun onRetry()
    fun onDelete(id: Long)
}
```

实现方式：

- `query` + `filter` 用 `MutableStateFlow`，`flatMapLatest` 调 Repository。
- 多个 Flow（列表、总数、临期数）用 `combine`，统一映射四态。
- 删除成功后发 `ShowMessage("已删除")`；失败发错误文案。
- 搜索输入做 300ms 防抖（`debounce`），避免每次按键都查库。

### 6.2 IngredientDetailViewModel

```kotlin
data class IngredientDetailUiModel(
    val id: Long,
    val name: String,
    val category: String,
    val quantityLabel: String,
    val storedAtLabel: String,
    val expiryAtLabel: String,
    val daysLeftLabel: String,
    val status: FreshnessStatus,
)

sealed interface IngredientDetailEvent {
    data object Back : IngredientDetailEvent
    data class ShowMessage(val message: String) : IngredientDetailEvent
}

class IngredientDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IngredientRepository,
) : ViewModel() {
    val uiState: StateFlow<UiState<IngredientDetailUiModel>>
    fun onDelete()
    fun onRetry()
}
```

- 从 `SavedStateHandle["ingredientId"]` 取 id，避免 UI 重复传参。
- Repository 发射 `null` → `Empty`，文案“该食材已被删除”，提供返回。
- 删除确认由 Screen 弹 `AlertDialog`，确认后调 `onDelete()`。

### 6.3 AddIngredientViewModel

```kotlin
data class AddIngredientFormState(
    val name: String = "",
    val category: String = "",
    val storedAt: Long = System.currentTimeMillis(),
    val shelfLifeDays: String = "",
    val quantity: String = "",
    val unit: String = "",
    val nameError: String? = null,
    val shelfLifeError: String? = null,
    val quantityError: String? = null,
    val isSaving: Boolean = false,
    val canSave: Boolean = false,
)

sealed interface AddIngredientEvent {
    data object Saved : AddIngredientEvent
    data class ShowMessage(val message: String) : AddIngredientEvent
}

class AddIngredientViewModel(
    private val repository: IngredientRepository,
) : ViewModel() {
    val formState: StateFlow<AddIngredientFormState>
    fun onNameChange(value: String)
    fun onCategoryChange(value: String)
    fun onStoredAtChange(value: Long)
    fun onShelfLifeChange(value: String)
    fun onQuantityChange(value: String)
    fun onUnitChange(value: String)
    fun onSave()
}
```

- 表单状态是 `StateFlow`，不是 `UiState`；保存时按钮显示进度。
- 校验在 ViewModel + Repository 双重执行：ViewModel 负责即时提示，Repository 负责最终兜底。
- 保存成功发 `Saved`，Screen 导航返回并显示 Snackbar。
- 保存中禁止重复点击。

### 6.4 RecipeListViewModel

```kotlin
enum class RecipeListFilter { ALL, RECOMMENDED }
enum class RecipeListEmptyReason { NO_RECIPES, NO_INGREDIENTS, NO_MATCHES }

data class RecipeListItem(
    val recipe: RecipeUiModel,
    val match: RecipeMatchResult? = null,
)

data class RecipeListUiState(
    val filter: RecipeListFilter = RecipeListFilter.ALL,
    val content: UiState<List<RecipeListItem>> = UiState.Loading,
    val emptyReason: RecipeListEmptyReason? = null,
)

class RecipeListViewModel(
    private val recipeRepository: RecipeRepository,
    private val ingredientRepository: IngredientRepository,
) : ViewModel() {
    val uiState: StateFlow<RecipeListUiState>
    fun setFilter(filter: RecipeListFilter)
    fun retry()
}
```

- 同时观察菜谱与库存；库存只取 `quantity > 0` 的 `typeId` 集合。
- 全部：直接映射，不算匹配；推荐：无菜谱 → `NO_RECIPES`，无库存 → `NO_INGREDIENTS`，
  否则在 `Dispatchers.Default` 调 `RecipeMatcher.matchAll`，空结果 → `NO_MATCHES`。
- 推荐卡片展示等级、`已备齐 N/M`、全部缺少食材；空态动作分别去新增食材/在线搜索。

### 6.5 RecipeDetailViewModel

```kotlin
data class RecipeIngredientUiModel(
    val typeId: Long,
    val name: String,
    val category: String,
    val quantityLabel: String,
)

data class RecipeDetailUiState(
    val content: UiState<RecipeUiModel> = UiState.Loading,
    val isEditing: Boolean = false,
    val form: RecipeFormState = RecipeFormState.newInstance(),
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val errorMessage: String? = null,
    val updateSucceeded: Boolean = false,
    val deleted: Boolean = false,
    val match: RecipeMatchResult? = null,
    val availableTypeIds: Set<Long> = emptySet(),
    val hasInventory: Boolean = false,
)

class RecipeDetailViewModel(
    private val recipeRepository: RecipeRepository,
    private val ingredientRepository: IngredientRepository,
    private val recipeId: Long,
) : ViewModel() {
    val uiState: StateFlow<RecipeDetailUiState>
    fun retry()
    fun startEdit()
    fun cancelEdit()
    fun save()
    fun delete()
}
```

- `combine` 菜谱与库存后调 `RecipeMatcher.evaluate`；`flowOn(Dispatchers.Default)`。
- 食材行按 `typeId` 是否在 `availableTypeIds` 显示绿“已有”/红“缺少”；顶部显示等级与
  `已备齐 N/M`；无库存时提示先去添加食材。
- `steps` 按行拆分，展示时重新编号；编辑/删除保留原逻辑，删除二次确认。

### 6.6 OnlineRecipeListViewModel

```kotlin
sealed interface OnlineSearchResult {
    data object Idle : OnlineSearchResult
    data object Loading : OnlineSearchResult
    data object Empty : OnlineSearchResult
    data class Error(val message: String) : OnlineSearchResult
    data class Success(val recipes: List<OnlineRecipe>) : OnlineSearchResult
}

data class OnlineSearchUiState(
    val query: String = "",
    val queryError: String? = null,
    val result: OnlineSearchResult = OnlineSearchResult.Idle,
    val isRefreshing: Boolean = false,
    val errorDialogMessage: String? = null,
)

class OnlineRecipeListViewModel(
    private val repository: OnlineRecipeRepository,
) : ViewModel() {
    val uiState: StateFlow<OnlineSearchUiState>
    fun onQueryChange(query: String)
    fun search()
    fun refresh()
    fun retry()
    fun dismissErrorDialog()
}
```

- `search()` 校验空关键词/超过 40 字；取消上一次 Job，用 `requestId` + 当前关键词丢弃过期结果。
- `refresh()` 仅在已有成功结果时启用，保留列表并置 `isRefreshing`；失败只弹窗，不替换结果。
- 失败同时写 `Error` 与 `errorDialogMessage`；关闭弹窗后错误页仍可重试。
- 网络在 `DefaultOnlineRecipeRepository` 内切 IO，ViewModel 不直接使用 OkHttp/Retrofit。

### 6.7 OnlineRecipeDetailViewModel

```kotlin
data class OnlineRecipeDetailUiState(
    val content: UiState<OnlineRecipe> = UiState.Loading,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
    val errorDialogMessage: String? = null,
)

class OnlineRecipeDetailViewModel(
    private val repository: OnlineRecipeRepository,
    private val mealId: String,
) : ViewModel() {
    val uiState: StateFlow<OnlineRecipeDetailUiState>
    fun retry()
    fun saveToLocal()
    fun clearMessage()
    fun dismissErrorDialog()
}
```

- `init` 调 `getRecipe` 加载详情；返回 null → `UiState.Empty`，失败 → `Error` + 弹窗。
- `saveToLocal()` 防重复；成功 `saved = true`，由 `RecipeListViewModel` 的 Room Flow 自动刷新本地列表。
- 保存失败把 `Throwable` 映射为中文 `message`，并弹窗提示；页面保留在线内容。

### 6.8 刷新、表单即时校验与全局错误约定

- `IngredientListViewModel`、`RecipeListViewModel` 额外暴露 `isRefreshing: StateFlow<Boolean>`；`refresh()` 递增 `retrySignal` 重新订阅 Room Flow，首次发射或异常后复位。
- `OnlineRecipeListViewModel` 的 `isRefreshing` 在状态类中，`refresh()` 保留旧结果；成功/失败/取消均复位。
- 新增食材/新增菜谱 ViewModel 在首次 `save()` 之前不显示字段错误；首次失败后 `hasAttemptedSave = true`，后续 `onFormChange` 立即调用 `validated()`。
- 页面跳转由 `ui/common/AppErrorHandler.kt` 的 `safeNavigate`/`safePopBackStack`/`safeNavigateUp` 兜底；错误通过 `MutableSharedFlow<String>` 发到根 Scaffold 的 `SnackbarHost`。
- 数据层异常仍由各 ViewModel 转为 `UiState.Error` 或 `errorMessage`，不依赖错误总线；错误总线只处理导航等可恢复 UI 异常。

### 6.9 DashboardHomeViewModel（看板）

```kotlin
data class DashboardExportUiState(
    val isExporting: Boolean = false,
    val result: DashboardExportResult? = null,
)

sealed interface DashboardExportResult {
    data class Success(val file: CsvExportFile) : DashboardExportResult
    data class Failure(val message: String) : DashboardExportResult
}

class DashboardHomeViewModel(
    private val repository: DashboardRepository,
    private val exporter: DashboardCsvExporter,
) : ViewModel() {
    val uiState: StateFlow<DashboardUiState>
    val isRefreshing: StateFlow<Boolean>
    val exportState: StateFlow<DashboardExportUiState>
    fun retry()
    fun refresh()
    fun exportCsv()
    fun clearExportResult()

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory
    }
}
```

- `retrySignal.flatMapLatest` 订阅 `repository.observeIngredients()`；首次加载/错误重试先发 `Loading`，结果为空 → `Empty`，成功后在 `Dispatchers.Default` 调用 `DashboardStatsCalculator.calculate()`，发射 `Success(DashboardHomeContent(stats, ingredients))`，失败 → `Error(title, message)`。
- 主 App 写入触发 `notifyChange` 后，Flow 自动重查并刷新统计/饼图/趋势；`retry()` 用于错误恢复并清缓存。
- `refresh()` 防重入、清缓存、`isRefreshing=true`、递增 `retrySignal`；手动刷新期间不再 emit 全屏 `Loading`，保留旧 Success，结果至少展示 450ms 后复位；首次加载仍走全屏 Loading。
- `stateIn(viewModelScope, WhileSubscribed(5_000), Loading)`；查询在 `Dispatchers.IO`，统计在 `Dispatchers.Default`。
- `Error` 文案由 `DashboardDataException.toDashboardUserMessage()` 统一提供：未安装/权限不足/查询失败。
- `exportCsv()`：先防重入置 `isExporting=true`，调用 `repository.loadIngredients(forceRefresh=true)`；空数据直接失败；否则在 `Dispatchers.IO` 调 `DashboardCsvFormatter` + `exporter.export`，写 `result`，最后复位。
- 导出失败不改变 `uiState`；统计/饼图/趋势仍可浏览。UI 只消费 `exportState` 弹窗，不直接写文件。

### 6.10 SettingsViewModel

```kotlin
data class SettingsUiState(
    val content: UiState<AppSettings>,
    val isSaving: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val context: Context,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState>
    fun retry()
    fun update(transform: (AppSettings) -> AppSettings)
    fun consumeMessage()

    companion object {
        fun factory(repository: SettingsRepository, context: Context): ViewModelProvider.Factory
    }
}
```

- `retrySignal.flatMapLatest { repository.settings }` → `UiState.Loading/Success/Error`；DataStore 默认值保证正常路径不出现空白。
- `update()` 防重入置 `isSaving=true`；调用 Repository 后更新 `content`，写 `message=“设置已保存”`，再按通知开关调用 `reschedule`/`cancel`。
- 保存失败写 `messageIsError=true` 与中文错误；UI 用 Snackbar 展示并消费。
- 通知权限状态不是 DataStore 字段：`SettingsScreen` 用 `Context.hasNotificationAccess()` + `ON_RESUME` 刷新，避免把系统权限状态持久化。

## 7. 线程与生命周期

| 操作 | 调度 |
| --- | --- |
| Room `Flow` 查询 | Room 查询执行器，UI 在 `viewModelScope` 收集 |
| Room `suspend` 写入 | Room 事务执行器；Repository 可包 `withContext(io)` |
| Retrofit 网络请求 | `safeApiCall` 内 `withContext(Dispatchers.IO)` |
| 多 DAO 事务 | `RoomDatabase.withTransaction { ... }` |
| Preferences DataStore 读写 | `Dispatchers.IO`（`edit` + `withContext`） |
| WorkManager 重排 | `WorkManager.enqueueUniquePeriodicWork`，不阻塞 UI |
| CSV 写文件 | `Dispatchers.IO` |
| ContentResolver 查询 | `Dispatchers.IO` |
| 看板统计计算 | `Dispatchers.Default`（`DashboardStatsCalculator`） |
| 到期检查 Worker | `CoroutineWorker` + `Dispatchers.IO`；通知构造也在 Worker 内 |
| 日期/剩余天数计算 | 纯函数，可在主线程；数据量大时移到 Default |

UI 收集：

```kotlin
val state by viewModel.uiState.collectAsStateWithLifecycle()
```

不要在 Composable 中 `LaunchedEffect` 里直接 `repository.observe...collect`；
不要在 `remember` 中创建 DAO。

## 8. 错误处理

本轮未抽统一的 `AppError` 类型；错误映射分散在三个边界：本地 `IngredientError`/`RecipeError`、网络 `NetworkResult.safeApiCall`，由 ViewModel 转成页面文案。

映射：

| 异常 | 用户文案 |
| --- | --- |
| `IllegalArgumentException` | 业务校验的具体中文（如“保质期需为 1–36500 天”） |
| `NoSuchElementException` | “食材不存在或已被删除” |
| `SQLiteConstraintException` | “数据冲突，请检查食材名称后重试” |
| `SQLiteException` | “数据库操作失败，请稍后重试” |
| 网络超时/DNS/连接失败 | “请求超时，请检查网络后重试” / “无法连接菜谱服务，请检查网络或稍后重试” |
| HTTP 4xx/5xx | “菜谱服务暂时不可用（HTTP xxx），请稍后重试” |
| 响应解析失败 | “菜谱数据解析失败，请稍后重试” |
| 导航 `IllegalArgumentException`/`IllegalStateException` | “页面打开失败，请返回后重试” / “页面暂时无法打开，请稍后重试” |
| 其它 `Throwable` | 页面兜底文案（如“食材加载失败，请重试”） |

原则：

- UI 只展示 `message`，不展示堆栈/类名。
- `Error` 状态必须提供“重试”；重试由 ViewModel 重新触发查询。
- 非致命错误用 Snackbar，不把整页切到 Error（例如删除失败但列表还在）。
- 下拉刷新失败时保留旧列表，只弹窗提示；不得把已有内容替换成错误页。

## 9. 依赖组装

食材模块已手工组装，不引入 Hilt：

```kotlin
class FridgeApplication : Application() {
    val database by lazy { FridgeDatabase.getInstance(this) }

    val ingredientRepository: IngredientRepository by lazy {
        DefaultIngredientRepository(databaseProvider = { database })
    }

    val recipeRepository: RecipeRepository by lazy {
        DefaultRecipeRepository(databaseProvider = { database })
    }

    val onlineRecipeRepository: OnlineRecipeRepository by lazy {
        DefaultOnlineRecipeRepository(
            api = RecipeApiClient.api,
            recipeRepository = recipeRepository,
            context = this,
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        DefaultSettingsRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        ExpiryNotifications.createChannel(this)
        applicationScope.launch {
            val settings = settingsRepository.settings.first()
            ExpiryReminderScheduler.ensureScheduled(this@FridgeApplication, settings)
        }
    }
}
```

ViewModel 由 `FridgeNavHost` 用 `viewModel(factory = ...)` 创建，Repository 从
`applicationContext as FridgeApplication` 取得；食材/本地菜谱/在线菜谱共用同一组装模式。
不要在 Composable 中直接 `new` Repository。

## 10. 测试计划

| 层 | 测试 |
| --- | --- |
| DAO | 内存 Room：插入、到期区间、关联查询、级联删除、RESTRICT |
| Repository | fake DAO：名称规范化、品类复用、事务回滚、校验、错误映射 |
| Domain | `RecipeMatcherTest`：三级分类、稳定排序、已有/缺少名称、空库存、空菜谱；`ExpiryCalculatorTest`：到期日、0..3 天、已过期 |
| Work | `ExpiryReminderSchedulerTest`：09:00 前/后/准点初始延迟；Worker 后续用 `WorkManagerTestInitHelper` 覆盖权限降级与通知合并 |
| ViewModel | `kotlinx-coroutines-test` + Turbine：四态顺序、防抖、事件只发一次 |
| Network | 当前 JVM 单测未覆盖网络层：搜索为本地索引过滤，详情 Markdown 拉取/404/超时/断网由代码审查与断网演示验证；`NetworkResult` 统一异常映射 |
| Compose | Loading/Empty/Error/Success 快照；点击卡片路由；表单校验 |
| Migration | `MigrationTestHelper`：v1 数据 → v2，检查品类回填、外键、索引 |
| Dashboard | Provider 权限/未安装/查询失败、Cursor 列名与映射；`DashboardCsvFormatterTest` 覆盖 BOM/CRLF/转义/状态/数量；旧系统存储权限分支需 API 28 仪器测试 |

## 11. 当前实现边界

已完成：

- 数据表 v2（品类主数据 + 库存 + 菜谱 + 多对多关联）。
- Repository 接口与 Draft 模型。
- `DefaultIngredientRepository`：事务、校验、品类复用、异常包装。
- `DefaultRecipeRepository`：事务、菜谱/食材关联维护、校验、异常包装。
- `DefaultOnlineRecipeRepository` + `NetworkResult`：HowToCook 中文菜谱库本地索引搜索/内置与 CDN 详情、异常文案、保存到本地；Retrofit 仅拉取 Markdown，Gson 仅解析本地索引。
- `domain/matching/RecipeMatcher`：完全可制作/缺 1 种/缺多种分级、稳定排序、已有/缺少名称。
- `RecipeMatcherTest`：6 个纯 JVM 用例通过（含空菜谱排序与名称兜底）。
- 食材 3 个 ViewModel、本地菜谱 3 个 ViewModel、在线菜谱 2 个 ViewModel、设置 1 个 ViewModel。
- 食材/菜谱列表、详情、新增/编辑页面接入 Room 与四态 UI；在线搜索/详情接入本地索引、内置 Markdown 与网络拉取，三 Tab 导航；设置/关于页接入 DataStore。
- 菜谱列表“全部/推荐”筛选、等级徽标、已备齐数量、缺少食材；详情食材已有/缺少高亮。
- 菜谱新增/编辑共用 `RecipeForm`，支持动态食材清单与多行做法；在线菜谱保存复用同一事务。
- `ExpiryCalculator` + `ExpiryCheckWorker` + `ExpiryReminderScheduler`：默认 09:00、用户可配置提前天数/时间、合并通知、点击跳食材库；设置变更 REPLACE、关闭通知取消。
- `SettingsRepository` + `AppSettings` + `SettingsViewModel`：Preferences DataStore 持久化四项配置，IO 协程读写，保存后重排任务。
- `SettingsScreen` / `AboutScreen`：权限状态/去设置、天数 stepper、TimePickerDialog、通知 Switch、版本与功能说明。
- `NotificationPermissionBanner`：Android 13+ 说明/申请/拒绝/永久拒绝“去设置”，未授权仍可查看状态。
- `AppSettingsTest` 3 个、`ExpiryCalculatorTest` 5 个、`ExpiryReminderSchedulerTest` 5 个、`RecipeMatcherTest` 6 个，主 App 共 19 个 JVM 单测通过。
- 主 App `IngredientContentProvider`：signature 读写权限、只读 query、列白名单、MatrixCursor 输出。
- 看板 `DashboardHomeViewModel` + `DashboardRepository` + `IngredientProviderClient`：ContentResolver 数据通道、四态、未安装/权限/查询错误降级、60 秒缓存、手动强制刷新。
- `DashboardStatsCalculator`：总条目、0..3 天临期、已过期、分类条目数、未来 7 天趋势；`DashboardStatsCalculatorTest` 5 个 JVM 用例通过。
- 看板三张指标卡 + MPAndroidChart 分类饼图 + 趋势折线图；刷新保留内容，顶部进度至少 450ms。
- 看板 CSV 导出：`DashboardCsvFormatter`、`AndroidDashboardCsvExporter`、MediaStore/旧版文件、FileProvider、权限/失败弹窗；`DashboardCsvFormatterTest` 6 个 JVM 用例通过。
- `DashboardRepositoryCacheTest` 2 个用例通过（TTL 命中、强制刷新/清缓存/失败清空）。
- 看板单测共 13 个（统计 5 + 缓存 2 + CSV 6），主 App 19 个，全项目 32 个 JVM 单测通过。

未完成（下一轮）：

- 本地菜谱关键词搜索（当前在线搜索已改为本地索引过滤，本地菜谱列表仍只支持全部/推荐筛选）。
- 匹配的数量/单位换算、临期优先、别名归一。
- 按日期范围导出、趋势区间切换、云端上传。
