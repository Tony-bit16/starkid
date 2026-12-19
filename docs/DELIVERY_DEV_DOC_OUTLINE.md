# 开发文档完整大纲（课程交付版）

> 用途：毕业论文/课程设计《开发文档》的章节大纲。每节给出"写什么 + 素材出处"，
> 正文撰写时按小节展开即可；代码路径与提交号均可在仓库中复核。
> 仓库：github.com/Tony-bit16/starkid（分支 main）；文档基线提交：见 CHANGELOG 第十六/十七轮。

---

## 第一部分 需求分析

1.1 项目背景与目标
- 家庭冰箱食材管理痛点：过期浪费、不知道能做什么菜、库存无统计。
- 目标：主 App 管食材与菜谱，伴生 App 做数据看板，两 App 独立安装、数据打通。

1.2 用户角色与使用场景
- 家庭采购者（录入/消耗食材）、做饭者（查菜谱/看推荐）、数据关注者（看统计/导出 CSV）。

1.3 功能性需求（对应任务书逐条）
- 食材管理：名称/分类/入库时间/保质期天数/数量/单位六字段 CRUD。
- 菜谱管理：菜名/所需食材清单/做法步骤；本地 + 在线（HowToCook 中文菜谱库）双来源。
- 智能匹配：按现有食材输出"完全能做/部分能做"及缺失清单。
- 保质期提醒：到期前 N 天（默认 3，可调 1~7）推送合并通知。
- 伴生看板：跨 App 只读数据、分类统计可视化、7 天过期趋势、CSV 导出。

1.4 非功能性需求
- 三态 UI（加载/空/错误）全覆盖；权限拒绝可降级；主线程零 IO；minSdk 24。
- 素材：docs/REQUIREMENTS.md、docs/FEATURES.md。

## 第二部分 功能结构

2.1 模块划分图：`:refrigerator_main`（主 App）、`:dashboard_module`（看板）、`:core`（共享库）。
2.2 主 App 功能树：食材库（列表/详情/新增/搜索过滤）、菜谱库（列表/详情/本地 CRUD/推荐筛选）、在线搜索（搜索/详情/保存）、设置（提醒天数/巡检时间/通知开关/关于）、提醒服务（WorkManager 巡检+通知）。
2.3 看板功能树：指标卡、分类饼图、7 天趋势、手动/自动刷新、导出说明页、CSV 导出与打开。
2.4 页面清单与导航图：主 App 5 页 + 设置/关于，看板 2 页；列表→详情导航关系。
- 素材：docs/FEATURES.md、docs/UI_PROTOTYPE.md、docs/PROJECT_STRUCTURE.md。

## 第三部分 系统设计

3.1 总体架构：MVVM 分层图（UI → ViewModel → Repository → DataSource(Room/Retrofit/ContentProvider)）。
3.2 多模块设计：core 的职责边界（主题/日期口径/权限/网络基类/图表样式/文件工具/错误映射），两 App 依赖 core 但不互相依赖；看板经 ContentProvider 读主 App 数据而非共享数据库文件。
3.3 关键设计决策与理由
- 跨 App 数据用 signature 权限 ContentProvider：进程隔离、只读、同签名才可读（authority `com.fridge.main.provider`）。
- 状态暴露用 StateFlow + `stateIn(WhileSubscribed(5000))`：无订阅自动停止收集，防泄漏。
- 网络统一 `NetworkResult`  sealed 类 + `BaseRemoteDataSource`：错误映射集中一处。
- 图表样式收敛 core `ChartStyles`：两 App 视觉一致、MPAndroidChart 配置不重复。
3.4 线程模型：viewModelScope 协程 + Room/Retrofit suspend；WorkManager CoroutineWorker 每日 09:00 巡检（可配置）。
- 素材：docs/ARCHITECTURE.md、docs/MVVM_LAYER_DESIGN.md。

## 第四部分 数据库设计

4.1 E-R 图与表结构（四张表，字段与 `refrigerator_main/.../data/local/entity/` 源码一致）
- `ingredients`（库存批次）：id(PK)、type_id(FK→ingredient_types, RESTRICT)、name(展示快照)、category(展示快照)、stored_at(入库, epoch millis)、shelf_life_days、quantity(Double 允许小数)、unit；索引 type_id/name/category/stored_at。到期日不落库，由 stored_at+shelf_life_days 派生，避免两份数据不一致。
- `ingredient_types`（食材品类字典）：id(PK)、name、normalized_name(唯一索引, 匹配键)、category(索引)、default_unit、created_at。库存与菜谱共同引用品类，菜谱定义不随库存批次消亡。
- `recipes`（菜谱主表）：id(PK)、name(索引)、steps(做法文本, 换行分隔步骤)。
- `recipe_ingredients`（菜谱-品类多对多）：复合主键 (recipe_id, type_id)；FK recipe CASCADE、FK type RESTRICT；quantity、unit（"这道菜需要多少"）。
- 在线菜谱保存到本地即写入上述本地表（不另设来源列），离线可用。
4.2 索引与约束：normalized_name 唯一索引防重复品类；recipe_ingredients 复合主键防重复明细；删除菜谱级联删除明细、删除品类 RESTRICT 防孤儿数据；名称非空、数量>0 在 UI 层校验。
4.3 schema 导出与迁移策略：KSP `room.schemaLocation=schemas/`，版本升级凭 schema 写 Migration。
4.4 数据流图：录入→Room→Flow→ViewModel→UI；Provider 查询路径：看板→ContentResolver→主 App Provider→Room 只读查询。
- 素材：docs/DATA_MODEL.md、`refrigerator_main/src/main/java/com/fridge/main/data/local/`（Entity/Dao/Database）、`refrigerator_main/schemas/`。

## 第五部分 关键技术实现

5.1 保质期计算：core `ExpiryDates` 统一"本地日历日"口径（到期日=入库日+保质期天数，按日比较而非 24h 乘算），minSdk 24 靠 desugaring 支持 java.time。
5.2 匹配算法：`RecipeMatcher` 纯函数（名称规范化→集合覆盖→分级），单元测试覆盖边界；规范化兜底解决"西红柿/番茄"类异名。
5.3 在线菜谱：数据来自 Anduin2017/HowToCook 开源中文菜谱库；搜索读随包内置的约 68 道 `chinese_recipes_index.json` 索引做中文菜名/分类过滤，不依赖网络；详情优先读 12 道热门菜的内置 Markdown，否则经 jsDelivr（`https://gcore.jsdelivr.net/gh/Anduin2017/HowToCook@master/`）由 OkHttp/Retrofit 拉取（中文路径 URLEncoder 编码，connect 20s/read 30s/write 30s/call 45s，ScalarsConverter 返回 String）；`ChineseRecipeMarkdownParser` 解析 `## 操作`、`### 子标题`、`## 计算` 并回填食材用量；`BaseRemoteDataSource` 统一 IO 异常→NetworkResult.Failure 映射；断网降级弹窗。
5.4 提醒链路：WorkManager PeriodicWorkRequest（每日可配置时刻）→ 查询临期食材 → 合并通知（NotificationCompat，渠道"保质期提醒"）→ 点击 PendingIntent 跳食材库；通知权限（POST_NOTIFICATIONS）申请/拒绝/永久拒绝三态引导。
5.5 跨 App 通道：ContentProvider query 投影常量 + signature 权限 + `<queries>` 包可见性；Room 失效时 `notifyChange`，看板 ContentObserver（callbackFlow 封装，awaitClose 注销）+ 60s 进程缓存 + 手动刷新。
5.6 可视化：MPAndroidChart 环形饼图（中心总计文案）与折线图（数据点标注）；样式经 core `ChartStyles` 统一。
5.7 CSV 导出：UTF-8 BOM 头防 Excel 乱码；Android 10+ MediaStore `IS_PENDING` 两阶段写入公共 Downloads/Fridge；FileProvider 授权外部查看器；无查看器/存储满/写入失败分类降级。
5.8 设置持久化：Preferences DataStore（天数/时间/开关），变更即重排 WorkManager。
- 素材：对应源码文件 KDoc、docs/CHANGELOG.md 各轮记录。

## 第六部分 伴生模块设计

6.1 独立 APK 的约束与方案：不共享数据库文件、不用 sharedUserId；只读 Provider + signature 权限。
6.2 读取链路时序图：DashboardActivity → ViewModel → IngredientProviderClient(callbackFlow+Observer) → ContentResolver → 主 App Provider。
6.3 统计口径：按库存条目数统计（不把不同单位数量相加）；临期=到期前 3 天内；趋势=未来 7 天每日到期条数。
6.4 刷新与缓存三层机制：Observer 自动 / 60s 缓存 / 手动刷新加载态。
6.5 导出与降级矩阵：主 App 未装、无数据、读取失败、无查看器、存储满各自的用户可见行为。
- 素材：`dashboard_module/` 源码、docs/ARCHITECTURE.md §伴生通道。

## 第七部分 测试与问题记录

7.1 测试策略：单元测试（RecipeMatcher、ExpiryCalculator 边界）+ 手工回归清单（每轮真机/模拟器截图留证，存 screenshots/ 目录不入库）。
7.2 回归矩阵：三态 UI × 各数据页；权限授予/拒绝/永久拒绝；断网；导出成功/无查看器；跨 App 未安装主 App。
7.3 典型问题与解决记录（节选）
- PowerShell `Set-Content` 写 UTF-8 Kotlin 源码损坏中文 → 一律改用编辑工具/显式 UTF-8。
- Gradle 在 pwsh 中 stderr 警告触发 NativeCommandError 误报 exit 1 → 以 BUILD 行判定成败。
- Git ssh 在中文用户名下 HOME 解析为 GBK 乱码读不到私钥 → ASCII HOME（D:\ssh-home）绕过。
- MPAndroidChart 横屏高度异常 → 高度 coerceIn 限定 + 尺寸资源。
- Compose 枚举 `@StringRes` 属性需 `@get:StringRes` 才通过编译。
7.4 验收证据：Release 双包安装运行截图、crash buffer 空、单测全绿记录。
- 素材：docs/CHANGELOG.md、本仓库提交历史。

## 第八部分 项目总结

8.1 成果盘点：两 App + 共享 core、16+1 轮迭代、功能清单全覆盖（见 DELIVERY_FEATURES_ISSUES_HIGHLIGHTS.md）。
8.2 不足与展望：匹配为名称级而非语义级、跨词义同义词不识别；在线源单一（仅接入 HowToCook 中文菜谱库）；菜谱 Markdown 图片语法暂未渲染为图片、在线菜谱不加载菜品图片；趋势窗口固定 7 天；未做云同步与多设备；可引入 Hilt 简化注入、Coil 加载菜谱图片、Glance Widget 桌面小组件。
8.3 个人收获：MVVM 分层纪律、协程生命周期、跨进程数据共享、降级式设计思维、工程化（多模块/资源规范/文档同步）。

---

## 附录

A. 环境清单：AGP 8.13.2 / Gradle 8.13 / Kotlin 2.2.10 / KSP 2.2.10-2.0.2 / Compose BOM 2026.02.01 / Room 2.8.5 / Navigation 2.9.8 / Retrofit 2.11.0 / OkHttp 4.12.0 / Gson 2.11.0 / WorkManager 2.10.1 / DataStore 1.1.7 / MPAndroidChart v3.1.0 / desugaring 2.1.5；minSdk 24、compileSdk 36(minor 1)、JVM 17。
B. 交付物索引：README.md、docs/ 全目录、Release APK 路径、录屏脚本、PPT 大纲。
