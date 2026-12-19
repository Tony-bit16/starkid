# 版本更新记录

> 按开发轮次记录。提交哈希对应 `main` 分支的实际 Git 历史。

## 第十九轮：在线搜索切换为 HowToCook 中文菜谱库（本轮）

- 在线搜索切换为 HowToCook 中文菜谱库（本地 68 道索引 + jsDelivr Markdown 详情，12 道热门内置离线兜底），移除 TheMealDB 接入与中文关键词翻译器。
- 搜索只读随包内置的 `assets/chinese_recipes_index.json`（约 68 道，含名称/分类/仓库 path/内置文件名），本地做中文菜名/分类过滤，中文输入即时出结果、不依赖网络；旧 `OnlineKeywordTranslator`（90+ 中英词条）与 `MealDto` 已删除，Retrofit 不再使用 Gson converter（Gson 仅用于解析本地 JSON 索引）。
- 详情优先读取 `chinese_recipes/r0001.md` 这类 ASCII 编号内置文件（12 道热门菜：红烧肉、宫保鸡丁、西红柿炒鸡蛋、水煮鱼、麻婆豆腐、糖醋排骨、酸辣土豆丝、蛋炒饭、可乐鸡翅、回锅肉、鱼香肉丝、清蒸鲈鱼），无内置副本再经 jsDelivr 拉取 HowToCook Markdown；`ChineseRecipeMarkdownParser` 解析 `## 操作`、`### 子标题`、`## 计算` 并回填食材用量。
- 在线详情页标题为“在线菜谱详情”，来源标注“HowToCook 开源中文菜谱”；搜索结果卡片副标题为“点击查看详情 ›”；列表页只使用索引元数据，不解析详情。
- 导航参数使用 URLEncoder/URLDecoder 处理含 `/` 的菜谱 path；新增/更新的 JVM 单元测试合计 32 个。
- Release 双包约 9.9MB / 8.35MB，未开启 R8/混淆；已知限制：菜谱 Markdown 图片语法暂未渲染、跨词义同义词不识别。

## 第十八轮：在线菜谱搜索支持中文关键词（历史条目，已由第十九轮取代）

- 目标提交 `feat: 在线菜谱搜索支持中文关键词自动转英文`。
- 新增 `OnlineKeywordTranslator`（domain/online，纯函数）：常见中文食材/菜名按最长匹配转 TheMealDB 英文检索词（鸡肉→chicken、番茄炒蛋→egg 等 90 余词条）；英文查询行为不变。
- 在线搜索页：命中词典时显示“已转为英文检索词”提示；未收录的中文词不发网络请求并给出可操作提示；新增“热门搜索”中文关键词 chips，设备无中文输入法也可点选搜索。
- 本地食材/菜谱输入框本就无字符限制，中文输入由系统输入法负责（模拟器需安装或切换中文 IME）。
- 单元测试 `OnlineKeywordTranslatorTest` 5 例全绿；`:refrigerator_main:compileDebugKotlin` + `testDebugUnitTest` BUILD SUCCESSFUL。

## 第十七轮：项目最终验收收尾与交付素材

- 目标提交 `docs: 项目最终收尾，整理交付文档与演示素材`。
- 清理审计：全项目无调试日志/TODO/临时代码；仓库无 bak/tmp/备份残留。
- Release 测试包：两 App release buildType 增加 debug keystore 签名（注释说明正式发包换生产 keystore）；`assembleRelease` 产出 refrigerator_main-release.apk（约 9.9MB）与 dashboard_module-release.apk（约 8.35MB），未开启 R8/混淆。
- 运行验证：Pixel_7 模拟器安装双包成功、双进程存活、crash buffer 空；主 App 列表与通知权限降级横幅、看板指标卡/饼图/趋势空态截图取证（screenshots/release_*.png，不入库）。
- 新增交付文档四件套：录屏脚本（双 App 各 3 分钟分镜+话术）、开发文档八部分大纲、答辩 PPT 11 页大纲、功能清单/已知问题/代码亮点/答辩重点。
- 数据库章节大纲与 Entity 源码逐字段核对（ingredients/ingredient_types/recipes/recipe_ingredients 四表）。

## 第十六轮：全项目重构与资源统一

- 目标提交 `refactor: 抽取公共工具类，统一资源规范，优化代码架构`。
- 新增共享 Android library `:core`（`com.fridge.core`）：主题基座、日期计算、通知权限、错误映射/上报、网络基类、数量格式化、图表样式 `ChartStyles`、文件工具 `DownloadFiles`、共享 colors/dimens/strings。
- 看板接入 core：图表样式与色板、CSV 缓存/公共目录写入/查看器打开全部委托 core；`Failure/Error` 改携带 `@StringRes`，全模块文案入 `strings.xml`、尺寸入 `dimens.xml`。
- 主 App UI 全量字符串/尺寸资源化：硬编码中文与 `.dp/.sp` 字面量抽到模块 strings/dimens 或复用 core token。
- 生命周期复核：ContentObserver 在 `callbackFlow.awaitClose` 注销；全部异步在 `viewModelScope`；`FridgeDatabase` @Volatile+双检单例；`FridgeApplication.applicationScope` 仅进程级装配且有注释；无 GlobalScope 泄漏。
- 命名与注释：全模块类级 KDoc 100% 覆盖；命名核查通过（无匈牙利命名，Composable 按 PascalCase 约定）。
- 业务逻辑与交互效果零改变，仅结构/资源/注释调整。

## 第十五轮：看板趋势图与刷新缓存

- 目标提交 `feat: 伴生看板新增过期趋势折线图，优化数据刷新机制`。
- 未来 7 天过期趋势折线图：按到期日聚合、空日期补 0、数据点标注每日数量。
- 顶栏手动刷新：强制查询、保留旧内容、按钮“刷新中…”与顶部进度至少 450ms。
- Repository 60 秒进程级缓存；主 App 变更与手动刷新强制最新。
- 趋势空态；横竖屏响应式布局。

## 第十四轮：设置页与 DataStore

- `e6653f3` `feat: 新增设置页，DataStore保存应用配置与预警参数`。
- 食材库顶部设置入口；提前 1–7 天、每日提醒时间、通知总开关。
- Preferences DataStore `fridge_settings` 持久化，读写走 IO；关于页。
- WorkManager 按配置重排，Worker 读取提前天数与通知开关。

## 第十三轮：全项目体验优化

- `52c1988` `feat: 全项目UI打磨，bug修复，代码注释完善`。
- 统一主 App 与看板的 Shape 尺度（6/10/14/18/24dp）、卡片圆角与阴影。
- 看板通过 Room `InvalidationTracker` → ContentProvider `notifyChange` → `ContentObserver` 实时同步。
- 菜谱匹配增加规范化名称兜底，兼容历史同名不同 `typeId` 数据。
- 修复“同一天”判断依赖固定 24 小时的问题，增加夏令时 23/25 小时日测试。
- 在线搜索进入自动聚焦、搜索后自动收起键盘。
- CSV 增加 UTF-8 BOM 字节级测试。
- 补充功能清单与版本记录。

## 第十二轮：看板 CSV 导出

- `476bc31` `feat: 伴生看板实现统计数据CSV导出功能`
- 全量食材 CSV：名称、分类、数量、单位、入库时间、剩余保质期、过期状态。
- Android 10+ MediaStore Downloads；Android 7–9 旧版 WRITE 权限。
- FileProvider 打开缓存副本；无查看器/无数据/无主 App/空间不足提示。
- UTF-8 BOM + CRLF，5 个 CSV 单测。

## 第十一轮：看板统计与饼图

- `e878b05` `feat: 伴生看板：库存分类统计 + 饼图可视化`
- MPAndroidChart 环形饼图、三张指标卡、响应式布局。
- 按库存条目数统计分类占比，0..3 天临期、负数过期。

## 第十轮：看板数据通道

- `4836d3d` `feat: 创建伴生数据看板模块，打通跨App数据通道`
- 主 App 只读 ContentProvider + signature 权限。
- 看板独立启动、真实明细、空态/错误态、导出页骨架。

## 第九轮：主 App 全链路联调

- `843780b` `feat: 主App全流程联调，完善异常处理与交互体验`
- 三列表下拉刷新、safe 导航、根 Snackbar、即时表单校验、统一 Shapes。

## 第八轮：保质期提醒

- `40d2c01` `feat: WorkManager定时检测，实现食材保质期通知提醒`
- WorkManager 每日巡检（默认 09:00）、合并通知、点击跳转食材库、通知权限降级、三色标签；第十四轮改为可配置。

## 第七轮：食材匹配推荐

- `64d19e4` `feat: 实现食材匹配菜谱自定义推荐算法`
- 完全可制作/缺少 1 种/缺少多种分级、推荐筛选、详情高亮、5 个单测。

## 第六轮：在线菜谱

- `98465cd` `feat: 接入Retrofit，实现在线菜谱搜索与一键保存到本地`
- TheMealDB 搜索/详情、网络异常降级、保存到 Room、三 Tab 导航。

## 第五轮：菜谱 Room CRUD

- `7f98b9e` `feat: 实现菜谱数据库存储与菜谱录入功能`
- 菜谱/食材多对多关联、列表/详情/新增编辑删除、表单校验。

## 第四轮：食材 Room CRUD

- `0cdd33c` `feat: 接入Room，实现食材本地增删改查持久化`
- 食材列表/详情/新增/编辑/删除、数据库异常错误态。

## 第三轮：导航骨架

- `7e1be0c` `feat: 搭建主App导航骨架，完成基础页面UI框架`
- 5 个基础页面、底部导航、列表→详情、通用加载/空/错误布局。

## 第二轮：数据模型与原型

- `ebed9da` `feat: 完善数据库模型，完成页面原型设计`
- `IngredientType` 品类主数据、菜谱-食材多对多、v1→v2 迁移、MVVM 契约、页面原型。

## 第一轮：项目初始化

- `80428d3` `feat: 项目初始化，完成实体设计与需求清单`
- 双模块工程、Room 实体/Dao/Database 草稿、页面清单、目录结构。

## 工程基线

- `9d93ba0` `chore: 切换 Gradle Wrapper 至阿里云镜像`
- `468e72c` `Initial commit`
