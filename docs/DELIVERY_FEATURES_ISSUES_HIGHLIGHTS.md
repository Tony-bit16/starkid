# 功能清单 · 已知问题 · 代码亮点 · 答辩重点

> 用途：验收核对与答辩准备一站式文档。功能清单可逐条勾选演示；已知问题如实记录并给规避/解释口径；亮点与答辩重点按"可能被问什么→怎么答"组织。
> 状态基线：第十七轮验收（Release 双包 + 模拟器运行验证通过）。

---

## 一、项目功能清单（全部已实现 ✅）

### 主 App《冰箱管家》（com.fridge.main）
| # | 功能 | 说明 | 状态 |
|---|---|---|---|
| 1 | 食材列表 | 入库倒序、三色状态（新鲜/临期/已过期）、实时搜索过滤、加载/空/错误三态 | ✅ |
| 2 | 新增食材 | 六字段表单（名称/分类/入库时间/保质期天数/数量/单位）、行内校验、日期选择器 | ✅ |
| 3 | 食材详情 | 到期日与剩余天数推算、编辑、删除 | ✅ |
| 4 | 本地菜谱 CRUD | 菜名/动态食材行/动态步骤行的增删改查 | ✅ |
| 5 | 智能匹配推荐 | 全部/推荐筛选、完全能做/部分能做分级、缺失食材清单、详情高亮已有食材 | ✅ |
| 6 | 在线菜谱 | HowToCook 中文菜谱库：约 68 道内置中文索引本地搜索、jsDelivr Markdown 详情、12 道热门菜内置离线兜底；中文即时搜索 + 热门关键词点选；加载态、断网错误态与重试、降级弹窗 | ✅ |
| 7 | 保质期提醒 | WorkManager 每日定时巡检（默认 09:00 可配置）、临期合并通知、点击跳食材库 | ✅ |
| 8 | 通知权限处理 | 申请说明、拒绝提示、永久拒绝引导去系统设置，拒绝后不崩溃 | ✅ |
| 9 | 设置页 | 提醒天数 1~7、巡检时间、通知开关（DataStore 持久化，改后即重排任务）、关于页 | ✅ |

### 伴生看板《食材看板》（com.fridge.dashboard）
| # | 功能 | 说明 | 状态 |
|---|---|---|---|
| 10 | 跨 App 数据读取 | signature 权限只读 ContentProvider；未装主 App/无数据/读取失败降级页 | ✅ |
| 11 | 指标卡 | 总食材数/临期/已过期三卡，颜色语义与主 App 一致 | ✅ |
| 12 | 分类饼图 | MPAndroidChart 环形图、中心总计、按库存条目数统计 | ✅ |
| 13 | 7 天过期趋势 | 折线图+数据点标注；无数据空态 | ✅ |
| 14 | 刷新机制 | ContentObserver 自动 + 60s 进程缓存 + 手动刷新加载态 | ✅ |
| 15 | CSV 导出 | UTF-8 BOM、MediaStore 写 Downloads/Fridge、导出说明页、成功弹窗、打开文件/无查看器降级 | ✅ |

### 工程与质量
| # | 项目 | 说明 | 状态 |
|---|---|---|---|
| 16 | 三模块架构 | core 共享库（主题/日期/权限/网络基类/图表样式/文件工具/错误映射/格式化） | ✅ |
| 17 | 资源规范 | 字符串/颜色/尺寸 token 化，ui 层零硬编码；KDoc 全覆盖 | ✅ |
| 18 | 单元测试 | RecipeMatcher、ExpiryCalculator 边界用例全绿 | ✅ |
| 19 | Release 测试包 | 双 APK debug keystore 签名、模拟器安装运行无崩溃 | ✅ |
| 20 | 文档体系 | README + docs 八份 + 交付四件套（录屏脚本/文档大纲/PPT 大纲/本文档） | ✅ |

---

## 二、已知问题与限制（如实记录）

| # | 问题 | 影响 | 现状处理/解释口径 |
|---|---|---|---|
| 1 | 在线源仅接入 HowToCook 中文菜谱库 | 内置索引约 68 道，未收录菜名搜索不到；跨词义同义词不识别；菜谱 Markdown 图片语法暂未渲染为图片 | 搜索页提供热门关键词 chips，索引外菜谱需后续扩充；属数据源与范围限制而非缺陷 |
| 2 | 匹配为名称规范化级，非语义级 | "番茄/西红柿"需靠同一品类字典归一，跨词义同义词不识别 | 品类字典 normalizedName 唯一索引兜底；语义匹配列为展望 |
| 3 | 趋势窗口固定 7 天 | 不能自定义区间 | 设计取舍（看板聚焦一周消耗规划）；展望可配置 |
| 4 | 统计按库存条目数，不按数量加总 | 不同单位（个/克/升）不可直接相加 | 有意设计，页面已注明统计口径 |
| 5 | WorkManager 周期任务存在系统调度弹性 | 巡检时刻不保证分钟级精确 | Android 后台调度机制使然；Doze 友好、重启后仍生效，优于 AlarmManager 手写 |
| 6 | Release 未开启混淆（isMinifyEnabled=false） | 包体偏大（约 9.9MB/8.35MB） | 测试包优先可调试性；正式发包开启 R8 并补 proguard 规则 |
| 7 | 无云同步/多设备备份 | 数据仅本机 | 范围外；展望项 |
| 8 | 在线菜谱不加载菜品图片，Markdown 图片语法暂未渲染 | 详情页无图 | 未引入图片库以控制范围；展望 Coil 与 Markdown 图片渲染 |
| 9 | CSV 仅全量导出 | 不能按分类/状态筛选导出 | 展望项 |
| 10 | 开发机 Git ssh 需 ASCII HOME 绕过中文用户名乱码 | 仅影响开发环境推送 | 环境问题解决（D:\ssh-home），与产品无关 |

---

## 三、代码核心亮点

1. **跨 App 只读数据通道**：独立 APK 间不共享数据库文件、不用 sharedUserId；signature 权限 + 只读 ContentProvider 投影，进程隔离且仅同签名可读；Room 失效 `notifyChange` 驱动看板秒级感知。
2. **三层刷新与缓存**：ContentObserver 自动刷新 + 60s 进程缓存抑制跨进程风暴 + 手动刷新显式加载态，兼顾实时性与性能。
3. **降级式设计贯穿**：断网、权限拒绝/永久拒绝、无查看器、未装主 App、存储满、空数据——每个失败路径都有用户可见的友好出口，全项目零空白页零崩溃。
4. **纯函数业务核心**：RecipeMatcher/ExpiryCalculator 与 UI、数据库完全解耦，边界用例单元测试覆盖；日期按"本地日历日"口径统一在 core `ExpiryDates`，两 App 语义一致。
5. **协程生命周期纪律**：StateFlow + `stateIn(WhileSubscribed(5000))` 无订阅即停；ContentObserver 在 `callbackFlow.awaitClose` 注销；数据库 @Volatile 双检单例；无 GlobalScope。
6. **统一错误模型**：`NetworkResult` sealed 类 + `BaseRemoteDataSource` 集中 IO 异常映射；UI 文案全部 `@StringRes`，ViewModel 零中文字面量，可本地化。
7. **资源与视觉 token 化**：core 集中 colors/dimens/strings/图表样式，两 App 共用；重构后 ui 层 `.dp/.sp` 字面量清零。
8. **CSV 工程细节**：UTF-8 BOM 解决 Excel 中文乱码；MediaStore `IS_PENDING` 两阶段写入保证半成品文件不可见；FileProvider 最小授权外部查看器。
9. **文档与代码同步纪律**：17 轮迭代每轮同步 README/docs/CHANGELOG；交付文档与源码字段逐一核对（如四表结构）。
10. **可验收证据链**：每轮真机/模拟器截图留证、Release 包安装运行验证、crash buffer 检查、单测记录。

---

## 四、答辩重点（常见问题与回答要点）

| 可能被问 | 回答要点 |
|---|---|
| 两个 App 怎么共享数据？为什么不直接读数据库文件？ | 进程隔离原则：直接读私有文件需 sharedUserId 或 root，破坏沙箱。采用 signature 权限只读 ContentProvider，主 App 控制投影与权限，看板只读；数据变更经 notifyChange 推送。 |
| 为什么用 WorkManager 而不是 AlarmManager/前台服务？ | 周期巡检需 Doze 友好、重启后自动恢复、约束条件（如充电/网络）声明式；CoroutineWorker 天然接入协程与 Room suspend API。 |
| 保质期"临期"怎么算？为什么不用时间戳差？ | 统一本地日历日口径：到期日=入库日+保质期天数；剩余天数按日期差而非 24h 乘算，避免"今晚 23 点入库明早算一天半"类误差；core `ExpiryDates` 单点实现。 |
| 如何保证不内存泄漏？ | viewModelScope 随页面销毁取消；`stateIn(WhileSubscribed)` 无订阅停止上游；Observer 在 awaitClose 注销；DB 单例；无 GlobalScope；Application 级 scope 仅做进程级装配。 |
| 三态 UI 怎么统一实现？ | 每个数据页 ViewModel 暴露 sealed UiState（Loading/Empty/Error/Content），UI 层 when 穷举渲染；错误文案资源化统一样式组件。 |
| Compose 里怎么用 MPAndroidChart？ | AndroidView 包裹传统 View；样式配置收敛 core `ChartStyles`，避免 Compose 重组重复配置；高度用尺寸资源 coerceIn 防横屏异常。 |
| CSV 中文乱码怎么解决？ | 写 UTF-8 BOM 头（EF BB BF），Excel 据此识别编码；同时 MediaStore 两阶段写入保证文件完整性。 |
| signature 权限机制？ | 主 App 声明 permission 且 protectionLevel=signature；看板 uses-permission 申请；仅当两 APK 签名一致时系统自动授予，否则 Provider 查询被拒——看板对此有错误态降级。 |
| 匹配算法复杂度与扩展性？ | 规范化 O(len) 后集合运算 O(n+m)；纯函数易单测；扩展语义匹配只需替换规范化函数，不影响分层。 |
| 项目最大难点？ | 跨进程数据通道的权限与刷新设计（signature + Observer + 缓存三层）与降级矩阵的完整性；其次是资源/错误文案的规范化重构。 |
