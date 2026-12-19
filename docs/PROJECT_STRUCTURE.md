# 项目目录结构

```text
Fridge/
├─ README.md                          # 项目说明、构建方式、当前范围
├─ build.gradle.kts                   # 根构建脚本，只声明插件版本
├─ settings.gradle.kts                # 仓库配置 + 两个 application 模块 + core library
├─ gradle.properties                  # AndroidX / Gradle JVM 参数
├─ gradlew / gradlew.bat              # Gradle Wrapper
├─ gradle/
│  ├─ libs.versions.toml              # 版本目录（AGP/Kotlin/Compose/Room/MPAndroidChart）
│  └─ wrapper/
│     ├─ gradle-wrapper.jar
│     └─ gradle-wrapper.properties    # Gradle 8.13
├─ docs/
│  ├─ REQUIREMENTS.md                 # 需求清单、页面清单、权限与验收
│  ├─ ARCHITECTURE.md                 # MVVM、数据边界、Provider 契约、测试策略
│  ├─ DATA_MODEL.md                   # v2 表结构、ER 图、迁移与匹配口径
│  ├─ MVVM_LAYER_DESIGN.md            # Entity/Dao/Repository/ViewModel 契约
│  ├─ UI_PROTOTYPE.md                 # 12 个页面布局、交互、状态与跳转
│  └─ PROJECT_STRUCTURE.md            # 本文件
│
├─ core/                              # 共享 Android library：com.fridge.core
│  ├─ build.gradle.kts                # Compose/core-ktx/coroutines/Retrofit/Gson/MPAndroidChart(api)
│  └─ src/main/
│     ├─ java/com/fridge/core/
│     │  ├─ chart/ChartStyles.kt      # 饼图/折线统一样式、色板、整数格式化器
│     │  ├─ domain/date/ExpiryDates.kt# 本地日历日到期计算
│     │  ├─ error/AppErrorReporter.kt # 统一错误上报入口
│     │  ├─ error/DataErrorMapper.kt  # 异常→@StringRes 用户文案映射
│     │  ├─ format/NumberFormats.kt   # 数量格式化
│     │  ├─ io/DownloadFiles.kt       # 缓存写入/MediaStore 发布/查看器打开
│     │  ├─ network/NetworkResult.kt  # NetworkResult + BaseRemoteDataSource
│     │  ├─ permission/NotificationPermissions.kt
│     │  └─ ui/theme/FridgeBaseTheme.kt
│     └─ res/values/                  # 共享 colors（含 chart_*）/dimens/strings
│
├─ refrigerator_main/                 # 主 App：冰箱管家
│  ├─ build.gradle.kts                # com.fridge.main，Compose + Room + KSP
│  ├─ proguard-rules.pro
│  ├─ schemas/                        # Room 导出 schema（v1、v2 均提交）
│  └─ src/main/
│     ├─ AndroidManifest.xml          # 声明 INTERNET、POST_NOTIFICATIONS、MainActivity
│     ├─ assets/
│     │  ├─ chinese_recipes_index.json # 内置约 68 道中文菜谱索引（名称/分类/path/file）
│     │  └─ chinese_recipes/          # 12 道热门菜内置 Markdown（r0001.md 等 ASCII 编号）
│     ├─ java/com/fridge/main/
│     │  ├─ FridgeApplication.kt      # 懒加载数据库/Repository；创建通知渠道、调度每日检查
│     │  ├─ MainActivity.kt           # 唯一 Activity；解析通知 extra，发出跳食材库信号
│     │  ├─ domain/
│     │  │  ├─ matching/
│     │  │  │  └─ RecipeMatcher.kt    # 纯 Kotlin 匹配算法：分级、排序、已有/缺少
│     │  │  └─ expiry/
│     │  │     └─ ExpiryCalculator.kt # 到期日、剩余天数、0..3 天临期口径
│     │  ├─ data/
│     │  │  ├─ local/
│     │  │  │  ├─ FridgeDatabase.kt   # @Database version=2，MIGRATION_1_2
│     │  │  │  ├─ dao/
│     │  │  │  │  ├─ IngredientDao.kt # 食材批次增删改查、到期/品类查询
│     │  │  │  │  ├─ IngredientTypeDao.kt # 食材品类查询/写入
│     │  │  │  │  └─ RecipeDao.kt     # 菜谱与所需食材关联查询
│     │  │  │  ├─ entity/
│     │  │  │  │  ├─ IngredientType.kt # 食材品类（字典），normalized_name 唯一
│     │  │  │  │  ├─ Ingredient.kt    # 食材库存批次，type_id 外键
│     │  │  │  │  ├─ Recipe.kt        # 菜谱实体
│     │  │  │  │  └─ RecipeIngredient.kt # 菜谱-品类多对多关联
│     │  │  │  └─ relation/
│     │  │  │     ├─ IngredientWithType.kt
│     │  │  │     ├─ RecipeIngredientWithType.kt
│     │  │  │     └─ RecipeWithIngredients.kt
│     │  │  ├─ remote/
│     │  │  │  └─ recipe/
│     │  │  │     ├─ RecipeApi.kt     # HowToCook Markdown 拉取接口
│     │  │  │     ├─ RecipeApiClient.kt # Retrofit/OkHttp/ScalarsConverter 单例（jsDelivr）
│     │  │  │     ├─ ChineseRecipeIndex.kt # 本地索引解析与中文菜名/分类过滤
│     │  │  │     ├─ ChineseRecipeMarkdownParser.kt # HowToCook Markdown 解析（操作/子标题/计算）
│     │  │  │     ├─ MealMapper.kt    # OnlineRecipe → RecipeDraft 保存映射
│     │  │  │     └─ OnlineRecipe.kt  # 在线菜谱领域模型
│     │  │  ├─ repository/
│     │  │  │  ├─ IngredientRepository.kt # 契约 + IngredientDraft
│     │  │  │  ├─ DefaultIngredientRepository.kt # Room 事务、校验、异常包装
│     │  │  │  ├─ RecipeRepository.kt     # 契约 + RecipeDraft/匹配模型
│     │  │  │  ├─ DefaultRecipeRepository.kt # 菜谱事务、关联维护、校验、异常包装
│     │  │  │  ├─ OnlineRecipeRepository.kt # 在线搜索/详情/保存契约
│     │  │  │  └─ DefaultOnlineRecipeRepository.kt # 本地索引/内置 Markdown/CDN 拉取 + 保存到本地
│     │  │  └─ settings/
│     │  │     ├─ AppSettings.kt        # 提醒天数/时间/通知开关值对象
│     │  │     └─ SettingsRepository.kt # Preferences DataStore 契约与实现
│     │  ├─ notification/
│     │  │  └─ ExpiryNotifications.kt # 渠道、合并通知、PendingIntent、canPost()
│     │  ├─ work/
│     │  │  ├─ ExpiryCheckWorker.kt   # CoroutineWorker：读设置、查库存、按 warningDays 筛选、发通知
│     │  │  └─ ExpiryReminderScheduler.kt # 唯一周期任务；默认 09:00，可配置并重排
│     │  ├─ provider/
│     │  │  ├─ IngredientProviderContract.kt # authority/权限/URI/列契约
│     │  │  └─ IngredientContentProvider.kt # 只读 query，MatrixCursor 输出食材
│     │  └─ ui/
│     │     ├─ FridgeApp.kt           # Scaffold、顶栏、底部「食材库/菜谱库/在线搜索」导航
│     │     ├─ common/
│     │     │  ├─ UiState.kt          # Loading/Empty/Error/Success
│     │     │  ├─ AppErrorHandler.kt  # 错误总线 + safeNavigate/safePopBackStack
│     │     │  └─ ScreenStateContent.kt # 四态分发，复用 components 下的通用布局
│     │     ├─ components/
│     │     │  ├─ StateLayouts.kt     # 通用加载/空/错误态布局
│     │     │  ├─ RefreshableContent.kt # Material3 下拉刷新容器
│     │     │  ├─ FridgeComponents.kt # 提示条、卡片、键值行、标签
│     │     │  ├─ FreshnessPill.kt    # 新鲜/临期/过期统一配色
│     │     │  └─ NotificationPermissionBanner.kt # 说明、申请、拒绝弹窗、去设置
│     │     ├─ model/
│     │     │  ├─ IngredientUiModel.kt # 食材展示模型、到期/数量派生
│     │     │  ├─ RecipeUiModel.kt     # 菜谱/所需食材展示模型
│     │     │  └─ FreshnessStatus.kt   # 新鲜/临期/过期状态
│     │     ├─ navigation/
│     │     │  ├─ Routes.kt           # 路由常量与 id 构造函数
│     │     │  └─ FridgeNavHost.kt    # 10 个目的地；食材/菜谱/在线/设置页注入依赖
│     │     ├─ screens/
│     │     │  ├─ ingredients/
│     │     │  │  ├─ IngredientListScreen.kt
│     │     │  │  ├─ IngredientListViewModel.kt
│     │     │  │  ├─ IngredientDetailScreen.kt
│     │     │  │  ├─ IngredientDetailViewModel.kt
│     │     │  │  ├─ AddIngredientScreen.kt
│     │     │  │  ├─ AddIngredientViewModel.kt
│     │     │  │  ├─ IngredientForm.kt
│     │     │  │  ├─ IngredientFormState.kt
│     │     │  │  └─ IngredientError.kt
│     │     │  ├─ recipes/
│     │     │  │  ├─ RecipeListScreen.kt
│     │     │  │  ├─ RecipeListViewModel.kt
│     │     │  │  ├─ RecipeDetailScreen.kt
│     │     │  │  ├─ RecipeDetailViewModel.kt
│     │     │  │  ├─ AddRecipeScreen.kt
│     │     │  │  ├─ AddRecipeViewModel.kt
│     │     │  │  ├─ RecipeForm.kt
│     │     │  │  ├─ RecipeFormState.kt
│     │     │  │  ├─ RecipeError.kt
│     │     │  │  ├─ RecipeMatchMapper.kt # RecipeWithIngredients → MatchableRecipe
│     │     │  │  ├─ RecipeMatchComponents.kt # 匹配等级徽标
│     │     │  │  ├─ OnlineRecipeListScreen.kt
│     │     │  │  ├─ OnlineRecipeListViewModel.kt
│     │     │  │  ├─ OnlineRecipeDetailScreen.kt
│     │     │  │  └─ OnlineRecipeDetailViewModel.kt
│     │     │  └─ settings/
│     │     │     ├─ SettingsScreen.kt     # 通知权限/天数/时间/开关/关于
│     │     │     ├─ SettingsViewModel.kt  # DataStore 读取、保存、重排任务
│     │     │     └─ AboutScreen.kt        # 版本、功能、数据边界
│     │     └─ theme/
│     │        └─ Theme.kt            # 绿/橙语义色，固定配色
│     └─ res/
│        ├─ drawable/
│        │  ├─ ic_launcher.xml
│        │  └─ ic_notification.xml    # 通知小图标
│        └─ values/
│           ├─ strings.xml
│           └─ themes.xml
│
└─ dashboard_module/                  # 伴生看板：独立 APK
   ├─ build.gradle.kts                # com.fridge.dashboard，Compose + MPAndroidChart + desugaring
   ├─ proguard-rules.pro
   └─ src/
      ├─ main/
      │  ├─ AndroidManifest.xml       # 独立 launcher；READ_INGREDIENTS + <queries>
      │  ├─ java/com/fridge/dashboard/
      │  │  ├─ DashboardActivity.kt   # 唯一 Activity
      │  │  ├─ domain/
      │  │  │  ├─ export/
      │  │  │  │  └─ DashboardCsvFormatter.kt # BOM/CRLF/转义/状态/数量格式
      │  │  │  └─ stats/
      │  │  │     └─ DashboardStatsCalculator.kt # 总数/临期/过期/分类 + 未来 7 天趋势
      │  │  ├─ data/
      │  │  │  ├─ export/
      │  │  │  │  └─ DashboardCsvExporter.kt # cache + MediaStore/旧版文件 + FileProvider
      │  │  │  ├─ model/
      │  │  │  │  └─ DashboardIngredient.kt # 只读投影 + DashboardDataException
      │  │  │  ├─ provider/
      │  │  │  │  ├─ IngredientProviderContract.kt # 与主 App 同步的 URI/列契约
      │  │  │  │  └─ IngredientProviderClient.kt # ContentResolver 查询/Cursor 映射 + DashboardIngredientSource 接口
      │  │  │  └─ repository/
      │  │  │     └─ DashboardRepository.kt # 数据通道接口 + 默认实现 + 60s 缓存/强制刷新
      │  │  └─ ui/
      │  │     ├─ DashboardApplication.kt # 进程级 DashboardRepository 单例（缓存跨 Activity）
      │  │     ├─ DashboardApp.kt     # 主页/导出说明页 + 刷新 + 导出/权限/结果弹窗 + BackHandler
      │  │     ├─ charts/
      │  │     │  └─ DashboardCharts.kt # MPAndroidChart 饼图/折线图封装
      │  │     ├─ components/
      │  │     │  └─ DashboardComponents.kt # 指标卡、四态组件
      │  │     ├─ model/
      │  │     │  └─ DashboardModels.kt # UiState + 统计模型
      │  │     ├─ screens/
      │  │     │  ├─ DashboardHomeScreen.kt
      │  │     │  ├─ DashboardHomeViewModel.kt
      │  │     │  └─ DashboardExportScreen.kt
      │  │     └─ theme/
      │  │        └─ Theme.kt
      │  └─ res/
      │     ├─ drawable/ic_launcher.xml
      │     ├─ xml/file_paths.xml      # FileProvider 只暴露 cache/exports
      │     └─ values/
      │        ├─ colors.xml          # 图表分类色
      │        ├─ strings.xml
      │        └─ themes.xml
      └─ test/
         └─ java/com/fridge/dashboard/
            ├─ data/repository/DashboardRepositoryCacheTest.kt # 2 个缓存单测
            ├─ domain/export/DashboardCsvFormatterTest.kt # 6 个 CSV 单测
            └─ domain/stats/DashboardStatsCalculatorTest.kt # 5 个统计/趋势单测
```

## 文件职责补充

### 主 App

- `Routes.kt`
  - `ingredients`：食材列表（一级）。
  - `ingredients/new`：新增食材。
  - `ingredients/detail/{ingredientId}`：食材详情。
  - `recipes`：本地菜谱列表（一级）。
  - `recipes/new`：新增菜谱。
  - `recipes/detail/{recipeId}`：本地菜谱详情。
  - `recipes/online`：在线搜索（一级）。
  - `recipes/online/{mealId}`：在线菜谱详情（`mealId` 为 HowToCook 仓库 path，含 `/` 时导航参数经 URLEncoder/URLDecoder 处理）。
  - `settings`：设置（提前天数/时间/通知开关/权限/关于）。
  - `about`：关于页。
- `FridgeApp.kt`：只负责 Scaffold、根 Snackbar、底部 3 个一级 Tab 与导航外壳，不查询数据库；食材页顶栏提供“设置”；详情/新增显示返回；所有导航走 safe 扩展函数。
- `ScreenStateContent.kt`：把 `UiState` 分发到通用加载/空/错误布局，成功态交给页面内容。
- `StateLayouts.kt`：`LoadingStateLayout`、`EmptyStateLayout`、`ErrorStateLayout`，所有数据页面复用。
- `AppErrorHandler.kt`：页面跳转等可恢复 UI 异常的错误总线；`safeNavigate`/`safePopBackStack` 捕获导航异常，根 Scaffold Snackbar 展示。
- `RefreshableContent.kt`：统一的 Material3 `PullToRefreshBox` 包装，仅用于已有内容的列表。
- `FridgeNavHost.kt`：10 个目的地；食材/菜谱/在线/设置页分别创建 ViewModel，并从 `FridgeApplication` 注入 Repository。
- `domain/matching/RecipeMatcher.kt`：纯 Kotlin、无 Android/Room 依赖；输入 `MatchableRecipe`、库存 `typeId` 与可选规范化名称集合，优先 typeId、同名不同 typeId 时名称兜底；单测在 `src/test/java/.../RecipeMatcherTest.kt`。
- `domain/expiry/ExpiryCalculator.kt`：纯函数计算到期日/剩余天数，`0..warningDays`（默认 3）天临期；UI 与 Worker 共用，单测在 `src/test/java/.../ExpiryCalculatorTest.kt`。
- `notification/ExpiryNotifications.kt`：创建渠道、合并通知、`PendingIntent` 跳食材库、`canPost()` 权限/渠道检查；不持有 Activity。
- `work/ExpiryCheckWorker.kt`：`CoroutineWorker` + `Dispatchers.IO` 读取 DataStore 设置、查询库存，按 warningDays 筛选临期并调用通知；关闭通知/无权限/无临期/异常均安全结束。
- `work/ExpiryReminderScheduler.kt`：唯一周期任务；启动用 `KEEP`，设置变更用 `REPLACE`，关闭通知时 `cancel`；默认 09:00，时间可配置；初始延迟测试在 `ExpiryReminderSchedulerTest.kt`。
- `ui/components/NotificationPermissionBanner.kt`：首次说明、系统申请、拒绝/永久拒绝提示、`ON_RESUME` 刷新。
- `MainActivity.kt`：`singleTop`；解析 `EXTRA_OPEN_INGREDIENTS`，通过信号让 `FridgeApp` 跳转食材库。
- `provider/IngredientProviderContract.kt`：跨 App 的唯一契约；authority、读写权限、URI、列名集中定义，看板保留同值副本。
- `provider/IngredientContentProvider.kt`：只读 Provider；校验调用 UID/读权限，`Dispatchers.IO` 查询 Room，`MatrixCursor` 输出；写操作全部拒绝。
- `data/local/`：不依赖 UI；Dao 返回 `Flow` 或 `suspend`，禁止在主线程调用。
- `data/remote/`：不依赖 UI；只由 `DefaultOnlineRecipeRepository` 调用；`NetworkResult` 统一异常，Retrofit 接口与 `ChineseRecipeMarkdownParser` 不做业务判断；`ChineseRecipeIndex` 从 assets 解析本地索引，Gson 仅用于本地 JSON，Retrofit 仅用 ScalarsConverter 拉取 Markdown。
- `data/local/entity/IngredientType.kt`：食材品类主数据，`normalized_name` 唯一；菜谱与库存共同引用。
- `data/local/entity/Ingredient.kt`：库存批次；`type_id` 外键到品类，`name/category` 为展示快照。
- `data/local/entity/RecipeIngredient.kt`：复合主键 `(recipe_id, type_id)`，双外键；表达菜谱-品类多对多。
- `data/local/relation/`：`IngredientWithType`、`RecipeIngredientWithType`、`RecipeWithIngredients`，用于一次性取回关联数据。
- `data/repository/`：`IngredientRepository`、`RecipeRepository`、`OnlineRecipeRepository` 为契约；三个 `Default*Repository` 负责事务、校验、品类复用、网络异常与保存映射。
- `data/settings/`：`AppSettings` 值对象与 `SettingsRepository`；Preferences DataStore `fridge_settings` 持久化提醒天数/时间/通知开关，读写走 IO。
- `ui/screens/settings/`：`SettingsScreen`（权限卡、天数 stepper、时间选择器、通知开关、关于入口、Snackbar）与 `SettingsViewModel`（DataStore Flow、保存、重排任务）；`AboutScreen` 展示版本与功能边界。
- `ui/model/IngredientUiModel.kt`：Entity → UI 的日期/数量/剩余天数转换，Composable 不直接做时间计算。
- `ui/model/RecipeUiModel.kt`：菜谱与所需食材的展示模型，拍平 `RecipeWithIngredients` 并按食材名排序。
- `ui/screens/ingredients/`：列表、详情、新增三套 Screen + ViewModel，共用 `IngredientForm`/`IngredientFormState`；`IngredientError` 做统一中文错误映射。
- `ui/screens/recipes/`：本地菜谱列表/详情/新增三套 Screen + ViewModel，列表提供“全部/推荐”筛选与匹配徽标，详情提供已有/缺少高亮；共用 `RecipeForm`/`RecipeFormState`；在线搜索/详情两套 Screen + ViewModel；`RecipeError` 做本地错误映射，`RecipeMatchMapper`/`RecipeMatchComponents` 负责匹配展示映射与徽标。

### 数据模型文档

- `DATA_MODEL.md`：v2 ER 图、四张表字段/索引/外键、迁移步骤、`RecipeMatcher` 匹配口径与边界。
- `MVVM_LAYER_DESIGN.md`：分层职责、DAO/Repository/ViewModel 契约、线程与错误映射。
- `UI_PROTOTYPE.md`：页面布局、组件、交互、状态矩阵、权限降级与可访问性。

### 看板

- `data/provider/IngredientProviderContract.kt`：与主 App 同 authority/权限/URI/列，注释要求两端同步修改。
- `data/provider/IngredientProviderClient.kt`：`resolveContentProvider` 判主 App 是否安装，`ContentResolver.query` 读取并映射 `DashboardIngredient`；同时用 `ContentObserver` + `callbackFlow` 暴露 `observeIngredients()`，主 App 写入后自动刷新。
- `data/repository/DashboardRepository.kt`：只读转发，页面不直接使用 `ContentResolver`。
- `domain/stats/DashboardStatsCalculator.kt`：纯 Kotlin 统计；总条目、0..3 天临期、已过期、分类条目数；不依赖 Android。
- `DashboardHomeViewModel.kt`：`retrySignal` 触发加载，输出 Loading/Empty/Error/Success；手动刷新单独维护 `isRefreshing` 并至少展示 450ms；在 `Dispatchers.Default` 调用统计器；`factory(context)` 从 `DashboardApplication` 取进程级 Repository。
- `DashboardHomeScreen.kt`：三张指标卡、分类饼图、数据来源、食材明细与导出入口；窄屏自适应图表高度。
- `DashboardCharts.kt`：MPAndroidChart 饼图（分类 + 条目数标签）与预留折线图封装。
- `data/export/DashboardCsvExporter.kt`：cache 副本 + MediaStore（API 29+）/旧版公共 Downloads（24–28）+ FileProvider URI；异常映射权限/空间/写入。
- `DashboardExportScreen.kt`：导出内容、字段、编码、文件名、保存位置与权限说明；实际导出由主页/顶栏触发。
- `DashboardStatsCalculatorTest.kt`：JVM 单测覆盖统计与边界；`DashboardCsvFormatterTest.kt` 覆盖 BOM/CRLF/转义/状态/数量格式。
- 看板没有 Room、没有 Entity；数据边界只有 ContentResolver。

## 构建产物位置

```text
refrigerator_main/build/outputs/apk/debug/refrigerator_main-debug.apk
dashboard_module/build/outputs/apk/debug/dashboard_module-debug.apk
```

`build/`、`.gradle/`、`local.properties` 均已在 `.gitignore` 中排除。
