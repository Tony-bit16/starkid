# -*- coding: utf-8 -*-
"""生成《冰箱管家双 App 开发文档》.docx（课程交付版）。

按 docs/DELIVERY_DEV_DOC_OUTLINE.md 八部分大纲展开为正文；
样式与答辩问答卷一致：微软雅黑、深绿标题、浅绿表格。
用法：python create_docx_dev.py
"""
import os
from docx import Document
from docx.shared import Pt, Cm, RGBColor, Inches
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn

FONT = "微软雅黑"
GREEN = RGBColor(0x2F, 0x6B, 0x4F)
DARK = RGBColor(0x21, 0x2B, 0x25)
GRAY = RGBColor(0x60, 0x6A, 0x63)
SCREENSHOTS = r"D:\Fridge\screenshots"
OUT = r"D:\Fridge\delivery\冰箱管家_开发文档.docx"


def set_run(run, size=10.5, bold=False, color=DARK, italic=False):
    run.font.name = FONT
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.italic = italic
    run.font.color.rgb = color
    rpr = run._element.get_or_add_rPr()
    rpr.get_or_add_rFonts().set(qn("w:eastAsia"), FONT)


def para(doc, text, size=10.5, bold=False, color=DARK, align=None,
         space_after=6, indent=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    if indent:
        p.paragraph_format.left_indent = Cm(indent)
    set_run(p.add_run(text), size=size, bold=bold, color=color)
    return p


def bullet(doc, text, size=10.5):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(3)
    set_run(p.add_run(text), size=size)
    return p


def heading(doc, text, level):
    h = doc.add_heading("", level=level)
    sizes = {1: 16, 2: 13, 3: 11.5}
    set_run(h.add_run(text), size=sizes.get(level, 11), bold=True, color=GREEN)
    h.paragraph_format.space_before = Pt(14 if level == 1 else 10)
    h.paragraph_format.space_after = Pt(6)
    return h


def table(doc, headers, rows, widths=None):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = t.rows[0].cells
    for i, htext in enumerate(headers):
        hdr[i].paragraphs[0].paragraph_format.space_after = Pt(2)
        set_run(hdr[i].paragraphs[0].add_run(htext), size=10, bold=True,
                color=GREEN)
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row):
            cells[i].paragraphs[0].paragraph_format.space_after = Pt(2)
            set_run(cells[i].paragraphs[0].add_run(str(val)), size=9.5)
    if widths:
        for i, w in enumerate(widths):
            for r in t.rows:
                r.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def shot(doc, name, caption, width=2.3):
    path = os.path.join(SCREENSHOTS, name)
    if not os.path.exists(path):
        return
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(path, width=Inches(width))
    para(doc, caption, size=9, color=GRAY,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_after=10)


def build():
    doc = Document()
    # 页面与默认样式
    sec = doc.sections[0]
    sec.top_margin = sec.bottom_margin = Cm(2.2)
    sec.left_margin = sec.right_margin = Cm(2.5)
    normal = doc.styles["Normal"]
    normal.font.name = FONT
    normal.font.size = Pt(10.5)
    normal.element.get_or_add_rPr().get_or_add_rFonts().set(
        qn("w:eastAsia"), FONT)

    # ===== 封面 =====
    for _ in range(5):
        para(doc, "", space_after=10)
    para(doc, "冰箱管家双 App", size=30, bold=True, color=GREEN,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_after=4)
    para(doc, "Android 原生开发文档", size=20, bold=True,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_after=18)
    para(doc, "食材管理 · 菜谱匹配 · 保质期提醒 · 伴生数据看板", size=12,
         color=GRAY, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=40)
    for line in ("答辩人：____________    学号：____________",
                 "指导教师：____________",
                 "代码仓库：github.com/Tony-bit16/starkid（main 分支）",
                 "文档日期：2026 年 12 月"):
        para(doc, line, size=11, align=WD_ALIGN_PARAGRAPH.CENTER,
             space_after=8)
    doc.add_page_break()

    # ===== 第一部分 需求分析 =====
    heading(doc, "第一部分  需求分析", 1)
    heading(doc, "1.1 项目背景与目标", 2)
    para(doc, "家庭冰箱的日常管理存在三个典型痛点：一是食材买回来放进冰箱后"
              "无人跟踪保质期，临期、过期造成浪费；二是面对现有食材不知道能做"
              "什么菜，采购与烹饪脱节；三是库存没有统计视角，无法回答\u201c冰箱"
              "里有什么、哪些快到期\u201d这类问题。")
    para(doc, "本项目目标是开发一套 Android 原生双 App 方案：主 App"
              "（refrigerator_main）负责食材与菜谱的全生命周期管理、在线菜谱"
              "搜索、智能匹配和保质期提醒；伴生看板 App（dashboard_module）作为"
              "独立安装的数据看板，只读主 App 数据，提供统计指标、分类饼图、"
              "7 天过期趋势与 CSV 导出。两个 App 独立打包、独立运行，通过"
              "ContentProvider 打通数据，体现\u201c小而完整的伴生模块\u201d设计。")
    heading(doc, "1.2 用户角色与使用场景", 2)
    bullet(doc, "家庭采购者：采购回来录入食材（名称/分类/数量/单位/入库时间/"
                "保质期天数），消耗后删除或修改，关注临期提醒。")
    bullet(doc, "做饭者：浏览菜谱库，用\u201c智能推荐\u201d按现有食材筛出"
                "\u201c完全能做/部分能做\u201d的菜谱及缺失清单；也可在线搜索"
                "（TheMealDB）并保存到本地。")
    bullet(doc, "数据关注者：打开看板 App 查看总量/临期/分类占比、未来 7 天"
                "到期趋势，并把明细导出 CSV 交给表格软件做进一步分析。")
    heading(doc, "1.3 功能性需求（对照任务书）", 2)
    table(doc, ["需求项", "内容", "验收口径"], [
        ["食材管理", "名称/分类/入库时间/保质期天数/数量/单位六字段 CRUD，"
                     "列表搜索过滤、详情、三色临期状态", "增删改查全流程 + 表单校验"],
        ["菜谱管理", "菜名/所需食材清单/做法步骤；本地 CRUD + 在线搜索"
                     "（TheMealDB）保存到本地", "动态食材行、步骤编辑、断网降级"],
        ["智能匹配", "按现有食材输出\u201c完全能做/部分能做\u201d分级与缺失"
                    "食材清单", "匹配算法单元测试全绿"],
        ["保质期提醒", "到期前 N 天（默认 3，可调 1~7）每日定时巡检，合并通知，"
                      "点击跳食材库", "通知权限三态引导 + WorkManager 重排"],
        ["伴生看板", "跨 App 只读数据、三指标卡、分类饼图、7 天趋势折线、"
                     "CSV 导出", "未装主 App / 空数据 / 读取失败均降级"],
    ], widths=[2.6, 7.6, 4.6])
    heading(doc, "1.4 非功能性需求", 2)
    bullet(doc, "所有数据页必须覆盖加载 / 空 / 错误三态，不允许白屏或崩溃。")
    bullet(doc, "权限（通知、存储）被拒绝时功能降级可用，永久拒绝给设置页引导。")
    bullet(doc, "主线程零 IO：数据库、网络、文件全部走协程 suspend 或 IO 调度器。")
    bullet(doc, "技术约束：Kotlin + Jetpack Compose + MVVM，禁止跨平台框架；"
                "minSdk 24、compileSdk 36、JVM 17。")
    para(doc, "素材出处：docs/REQUIREMENTS.md、docs/FEATURES.md。", size=9,
         color=GRAY)

    # ===== 第二部分 功能结构 =====
    heading(doc, "第二部分  功能结构", 1)
    heading(doc, "2.1 模块划分", 2)
    table(doc, ["模块", "类型", "职责"], [
        [":refrigerator_main", "Application", "主 App：食材/菜谱/在线搜索/匹配/"
                                              "提醒/设置，并对外提供数据 Provider"],
        [":dashboard_module", "Application", "伴生看板：统计指标/饼图/趋势/"
                                             "CSV 导出，只读消费主 App 数据"],
        [":core", "Library", "共享库：基础主题、日期口径、通知权限、网络基类、"
                             "图表样式、文件工具、错误映射"],
    ], widths=[4.2, 2.6, 8.0])
    para(doc, "两个 App 只依赖 :core，不互相依赖；看板不直接读主 App 数据库"
              "文件，而是经 signature 权限的 ContentProvider 只读访问，保证"
              "进程隔离与数据安全。")
    heading(doc, "2.2 主 App 功能树", 2)
    bullet(doc, "食材库：列表（三色临期状态、搜索过滤）→ 详情 → 新增/编辑"
                "（日期选择器、数量/单位校验）。")
    bullet(doc, "菜谱库：全部/智能推荐筛选、匹配等级与缺失食材标签、详情"
                "（现有食材高亮）、本地 CRUD（动态食材行/步骤）。")
    bullet(doc, "在线搜索：TheMealDB 关键字搜索、详情、保存到本地菜谱库；"
                "断网弹窗降级。")
    bullet(doc, "保质期提醒：ExpiryCalculator 本地日历日计算 + WorkManager "
                "每日 09:00（可在设置中改时间）巡检 + 合并通知。")
    bullet(doc, "设置：提醒天数（1~7）、巡检时间、通知开关、通知权限状态、"
                "关于页；Preferences DataStore 持久化，变更即重排 WorkManager。")
    heading(doc, "2.3 看板功能树", 2)
    bullet(doc, "首页：总条目/临期/分类数三指标卡、分类占比环形饼图（中心总计）、"
                "未来 7 天到期趋势折线、手动刷新（450ms 加载态）+ 60s 进程缓存 "
                "+ ContentObserver 自动刷新。")
    bullet(doc, "导出页：字段说明、权限提示、CSV 导出（公共目录 下载/Fridge/）"
                "与外部查看器打开；成功/失败/打开失败三弹窗。")
    heading(doc, "2.4 页面清单与导航", 2)
    para(doc, "主 App：食材列表 → 食材详情 / 新增编辑；菜谱列表 → 菜谱详情 / "
              "新增编辑；在线搜索 → 在线详情；设置 → 关于。看板：首页（统计）"
              "与导出页两个顶级页面，底部导航切换。界面运行示例：")
    shot(doc, "release_main_home.png", "图 2-1  主 App 食材库（Release 包实机截图）")
    shot(doc, "release_dash_home.png", "图 2-2  看板首页：指标卡 / 饼图 / 趋势"
                                      "（Release 包实机截图）")

    # ===== 第三部分 系统设计 =====
    heading(doc, "第三部分  系统设计", 1)
    heading(doc, "3.1 总体架构（MVVM 分层）", 2)
    para(doc, "UI（Compose）→ ViewModel（StateFlow）→ Repository → "
              "DataSource（Room / Retrofit / ContentProvider / DataStore）。"
              "UI 只订阅状态、只发意图；ViewModel 持有 UiState 密封类"
              "（Loading/Success/Empty/Error），用 viewModelScope 协程调 "
              "Repository；Repository 做数据源编排与领域转换；DataSource 负责"
              "具体 IO。每层单向依赖，错误在数据源边界统一映射为用户文案资源。")
    heading(doc, "3.2 多模块设计与 :core 边界", 2)
    table(doc, ["core 包", "内容", "两 App 的用法"], [
        ["ui.theme", "FridgeBaseTheme + colors/dimens", "主/看板 Theme 薄封装"],
        ["domain.date", "ExpiryDates 本地日历日口径", "ExpiryCalculator、看板趋势"],
        ["permission", "NotificationPermissions 三态", "主 App 提醒设置"],
        ["network", "NetworkResult / BaseRemoteDataSource", "在线菜谱"],
        ["chart", "ChartStyles（饼图/折线基础样式、色板）", "看板图表"],
        ["io", "DownloadFiles（缓存/公共目录/打开 Uri）", "CSV 导出"],
        ["error / format", "DataErrorMapper、formatQuantity", "错误文案、数量显示"],
    ], widths=[3.2, 6.4, 5.2])
    heading(doc, "3.3 关键设计决策与理由", 2)
    bullet(doc, "跨 App 数据用 signature 权限 ContentProvider"
                "（authority com.fridge.main.provider）：不用 sharedUserId、"
                "不共享数据库文件；只读、同签名才可访问，进程隔离天然防脏写。")
    bullet(doc, "状态暴露统一 StateFlow + stateIn(WhileSubscribed(5000))："
                "无订阅者 5 秒后自动停止上游收集，避免后台泄漏。")
    bullet(doc, "网络层 sealed class NetworkResult + BaseRemoteDataSource："
                "超时/断网/HTTP 错误映射集中一处，UI 只见 Success/Failure。")
    bullet(doc, "图表样式收敛 core ChartStyles：两 App 视觉一致，MPAndroidChart "
                "十余行配置不重复。")
    bullet(doc, "到期日不落库：由 stored_at + shelf_life_days 派生（ExpiryDates），"
                "单一事实来源，避免两份数据不一致。")
    heading(doc, "3.4 线程与生命周期模型", 2)
    para(doc, "全项目仅两处非 viewModelScope 作用域，均有注释说明："
              "FridgeApplication.kt:37 的进程级 applicationScope"
              "（SupervisorJob + Dispatchers.Default，仅装配用），以及 "
              "IngredientContentProvider.kt:80 的 runBlocking(Dispatchers.IO)"
              "（ContentProvider.query 是同步接口，阻塞在 Binder 线程而非主线程，"
              "属有意为之）。数据库单例 @Volatile + 双检锁；看板 "
              "IngredientProviderClient 用 callbackFlow 注册 ContentObserver，"
              "awaitClose 中注销，生命周期对称。")

    # ===== 第四部分 数据库设计 =====
    heading(doc, "第四部分  数据库设计", 1)
    heading(doc, "4.1 E-R 关系与表结构", 2)
    para(doc, "Room 数据库 FridgeDatabase 共四张表。核心关系：库存批次"
              "（ingredients）与菜谱明细（recipe_ingredients）共同引用食材品类"
              "字典（ingredient_types）；菜谱（recipes）与品类是多对多。")
    para(doc, "ingredients（库存批次表）", bold=True, space_after=3)
    table(doc, ["字段", "类型/约束", "说明"], [
        ["id", "INTEGER PK AUTOINCREMENT", "批次主键"],
        ["type_id", "FK→ingredient_types RESTRICT，索引", "所属品类；品类被引用时禁删"],
        ["name / category", "TEXT，各自索引", "录入时的展示快照，列表不联表"],
        ["stored_at", "INTEGER（epoch millis）", "入库时间"],
        ["shelf_life_days", "INTEGER", "保质期天数；到期日=入库日+天数（派生不落库）"],
        ["quantity / unit", "REAL / TEXT", "数量允许小数（0.5 kg）"],
    ], widths=[3.4, 5.4, 6.0])
    para(doc, "ingredient_types（食材品类字典表）", bold=True, space_after=3)
    table(doc, ["字段", "类型/约束", "说明"], [
        ["id", "INTEGER PK", "品类主键"],
        ["name", "TEXT", "展示名（如\u201c西红柿\u201d）"],
        ["normalized_name", "TEXT 唯一索引", "规范化名（匹配键，解决异名同物）"],
        ["category", "TEXT 索引", "默认分类"],
        ["default_unit / created_at", "TEXT / INTEGER", "默认单位与建档时间"],
    ], widths=[4.4, 4.4, 6.0])
    para(doc, "recipes（菜谱主表）与 recipe_ingredients（菜谱-品类明细表）",
         bold=True, space_after=3)
    table(doc, ["表", "字段与约束"], [
        ["recipes", "id PK；name（索引）；steps TEXT（做法，换行分隔步骤）"],
        ["recipe_ingredients", "复合主键 (recipe_id, type_id) 防重复明细；"
                               "FK recipe CASCADE（删菜谱连带删明细）、FK type "
                               "RESTRICT（品类被引用禁删）；quantity REAL、unit TEXT"],
    ], widths=[4.0, 10.8])
    para(doc, "在线菜谱（TheMealDB）保存时直接写入 recipes / recipe_ingredients / "
              "ingredient_types 本地表，不另设来源列，保存后完全离线可用。")
    heading(doc, "4.2 约束与校验分层", 2)
    bullet(doc, "数据库层：normalized_name 唯一索引防重复品类；复合主键防重复"
                "明细；外键 RESTRICT/CASCADE 防孤儿数据。")
    bullet(doc, "UI/ViewModel 层：名称非空、数量>0、保质期 1~3650 天、日期不晚于"
                "今天等表单校验，错误以字段级文案返回。")
    heading(doc, "4.3 schema 导出与迁移策略", 2)
    para(doc, "KSP 参数 room.schemaLocation 指向 refrigerator_main/schemas/，"
              "每次建库版本升级自动导出 schema JSON；后续版本变更凭 schema 差异"
              "编写 Migration，禁止 fallbackToDestructiveMigration 上生产。")
    heading(doc, "4.4 数据流", 2)
    para(doc, "主 App 内：录入 → Room 写入 → DAO Flow 自动重发 → Repository → "
              "ViewModel → UI 刷新；Room 失效同时触发 Provider notifyChange。"
              "跨 App：看板 ContentResolver.query → 主 App "
              "IngredientContentProvider（runBlocking 只读查询）→ Cursor → "
              "看板模型 → 统计计算（DashboardStatsCalculator 纯函数）。")

    # ===== 第五部分 关键技术实现 =====
    heading(doc, "第五部分  关键技术实现", 1)
    heading(doc, "5.1 保质期计算：统一本地日历日口径", 2)
    para(doc, "core/domain/date/ExpiryDates.kt 以\u201c本地日历日\u201d为唯一"
              "口径：到期日 = 入库日 + 保质期天数，比较用 LocalDate 而非 24 小时"
              "乘算，避免时区/夏令时导致的 off-by-one。minSdk 24 通过 "
              "coreLibraryDesugaring 2.1.5 使用 java.time。主 App "
              "ExpiryCalculator 与看板趋势计算共享同一口径。")
    heading(doc, "5.2 匹配算法：RecipeMatcher 纯函数", 2)
    para(doc, "domain/matching/RecipeMatcher.kt：输入现有食材品类集合与菜谱"
              "明细集合，按 normalized_name 做集合覆盖，输出分级结果——全部满足="
              "\u201c完全能做\u201d，部分满足=\u201c部分能做\u201d并列出缺失清单。"
              "纯函数无 Android 依赖，RecipeMatcherTest 覆盖空库存/空明细/异名/"
              "全缺失等边界。")
    heading(doc, "5.3 在线菜谱：Retrofit 统一错误映射", 2)
    para(doc, "data/remote/recipe/ 下 RecipeApi（Retrofit 接口）、"
              "RecipeApiClient（OkHttp 超时/构建）、MealDto/MealMapper"
              "（Gson 模型与领域转换）。core BaseRemoteDataSource 把 IOException/"
              "非 2xx/解析失败统一折叠为 NetworkResult.Failure（@StringRes 文案），"
              "UI 断网时弹窗降级，本地功能不受影响。")
    heading(doc, "5.4 提醒链路：WorkManager + 合并通知", 2)
    para(doc, "ExpiryReminderScheduler 按设置的时间生成 PeriodicWorkRequest"
              "（默认每日 09:00，设置变更即 cancel+重排）；ExpiryCheckWorker"
              "（CoroutineWorker）查询 N 天内到期食材，ExpiryNotifications 发"
              "单条合并通知（渠道\u201c保质期提醒\u201d），PendingIntent 点击直达"
              "食材库。POST_NOTIFICATIONS 权限做授予/拒绝/永久拒绝三态引导，"
              "拒绝后提醒逻辑静默降级、页面状态可见。")
    heading(doc, "5.5 跨 App 通道：Provider + Observer + 三层缓存", 2)
    para(doc, "主 App IngredientProviderContract 定义投影常量，"
              "IngredientContentProvider 以 signature 权限只读暴露 ingredients "
              "联品类视图；Room 数据失效时 notifyChange。看板 "
              "IngredientProviderClient 用 callbackFlow 封装 ContentObserver"
              "（awaitClose 注销），叠加 60 秒进程内缓存与手动刷新 450ms 加载态，"
              "三层机制兼顾实时性与跨进程开销；<queries> 声明包可见性，未装主 "
              "App 时进入专属降级文案。")
    heading(doc, "5.6 可视化：MPAndroidChart 统一样式", 2)
    para(doc, "分类占比用环形饼图（hole 52f，中心绘\u201c总计 N 条\u201d），"
              "趋势用折线图（数据点标注整数值）。core/chart/ChartStyles.kt 收敛"
              "色板（chart_* 9 色）、字号、线宽、网格与无数据文案，看板两个图表"
              "只喂数据不配样式；图表高度用 dimensionResource + coerceIn 适配"
              "横屏。")
    heading(doc, "5.7 CSV 导出：MediaStore 两阶段写入", 2)
    para(doc, "core/io/DownloadFiles.kt：Android 10+ 走 MediaStore Downloads "
              "的 IS_PENDING 两阶段写入公共目录 下载/Fridge/，旧版本写文件后"
              "MediaScanner 登记；CSV 头部写 UTF-8 BOM 防 Excel 乱码；导出后"
              "FileProvider 授权 + openContentUri 探测查看器（resolveActivity），"
              "无查看器/存储满/写入失败分类降级为对应文案。")
    heading(doc, "5.8 设置持久化：Preferences DataStore", 2)
    para(doc, "data/settings/SettingsRepository.kt 用 Preferences DataStore 存"
              "提醒天数（1~7）、巡检时刻（时/分）、通知总开关；SettingsViewModel "
              "collect 后联动 ExpiryReminderScheduler 重排任务，observerJob 重试"
              "前先 cancel 防并发重复调度。")

    # ===== 第六部分 伴生模块设计 =====
    heading(doc, "第六部分  伴生模块（看板 App）设计", 1)
    heading(doc, "6.1 独立 APK 的约束与方案", 2)
    para(doc, "课程要求伴生模块独立安装、独立验收。方案上排除 sharedUserId"
              "（已废弃且耦合签名）与共享数据库文件（破坏 Room 单写者模型），"
              "选择只读 ContentProvider + signature 权限：看板 APK 单独安装即可"
              "运行，主 App 未安装时呈现专属空态而非崩溃。")
    heading(doc, "6.2 读取链路", 2)
    para(doc, "DashboardActivity → DashboardHomeViewModel → "
              "IngredientProviderClient（callbackFlow + ContentObserver）→ "
              "ContentResolver.query → 主 App IngredientContentProvider → Room "
              "只读查询。异常经 Throwable.toDashboardUserMessageRes() 映射为"
              "@StringRes 资源（主 App 未装/无权限/查询失败/未知错误四类）。")
    heading(doc, "6.3 统计口径", 2)
    bullet(doc, "按库存条目数统计，不把不同单位的数量相加（0.5kg 牛肉 + 2 个"
                "番茄不合成\u201c2.5\u201d）。")
    bullet(doc, "临期 = 到期前 3 天内（含当天）；与主 App 提醒默认值一致。")
    bullet(doc, "趋势 = 未来 7 天每日到期条数，本地日历日分桶。")
    heading(doc, "6.4 刷新与缓存三层机制", 2)
    para(doc, "ContentObserver 数据变更自动刷新（实时层）；60 秒进程内缓存"
              "抑制频繁跨进程查询（节流层）；手动刷新强制穿透缓存并展示 450ms "
              "加载态（用户控制层）。")
    heading(doc, "6.5 导出与降级矩阵", 2)
    table(doc, ["场景", "用户可见行为"], [
        ["主 App 未安装", "专属空态：提示先安装主 App，不崩溃"],
        ["主 App 无数据", "空态插画 + 文案，图表显示\u201c暂无数据\u201d"],
        ["读取失败/无权限", "错误态 + 重试按钮，文案区分权限与查询失败"],
        ["导出时无查看器", "成功弹窗提示路径，打开失败单独降级文案"],
        ["存储满/写入失败", "对应错误弹窗，不静默吞错"],
    ], widths=[4.6, 10.2])

    # ===== 第七部分 测试与问题记录 =====
    heading(doc, "第七部分  测试与问题记录", 1)
    heading(doc, "7.1 测试策略", 2)
    bullet(doc, "单元测试（JVM）：RecipeMatcherTest（匹配分级/缺失清单/异名"
                "边界）、ExpiryCalculatorTest（日历日口径/0 天/跨年）、"
                "ExpiryReminderSchedulerTest（时刻计算/重排）；每轮回归全绿。")
    bullet(doc, "手工回归：每轮功能在模拟器/真机按清单过一遍并截图留证"
                "（screenshots/ 目录，gitignore 不入库），覆盖三态 UI、权限"
                "三态、断网、导出、跨 App 未安装等场景。")
    bullet(doc, "Release 验收：assembleRelease 双包直装（debug keystore 签名"
                "测试包），安装运行、logcat crash buffer 为空、核心页面截图取证。")
    heading(doc, "7.2 回归矩阵（摘要）", 2)
    table(doc, ["维度", "用例"], [
        ["三态 UI", "每个数据页 × 加载中/空/错误/成功"],
        ["权限", "通知：授予/拒绝/永久拒绝；存储：Q+ 与旧版本"],
        ["网络", "在线搜索：正常/断网/超时"],
        ["跨 App", "看板：主 App 已装/未装/无数据/Provider 异常"],
        ["导出", "成功打开/无查看器/存储满/写入失败"],
    ], widths=[3.2, 11.6])
    heading(doc, "7.3 典型问题与解决记录", 2)
    table(doc, ["问题", "根因与解决"], [
        ["Kotlin 源码中文损坏，K2 报 FileAnalysisException",
         "PowerShell Set-Content 默认编码写坏 UTF-8；一律改用编辑工具/显式 "
         "UTF-8，损坏文件 git checkout 恢复重做"],
        ["Gradle 在 pwsh 中 exit 1 但构建成功",
         "stderr 警告触发 NativeCommandError 误报；以 BUILD SUCCESSFUL 行判定"],
        ["git push 报 Permission denied (publickey)",
         "ssh 把中文用户名 HOME 解析成 GBK 乱码读不到私钥；密钥副本放 "
         "D:\\ssh-home，推送前设 HOME 绕过"],
        ["MPAndroidChart 横屏高度异常",
         "固定高度不适配；高度改 dimensionResource + coerceIn 上下限"],
        ["Compose 枚举 @StringRes 属性编译失败",
         "属性 getter 需显式 @get:StringRes 注解才被识别"],
    ], widths=[5.6, 9.2])
    heading(doc, "7.4 验收证据", 2)
    para(doc, "Release 双包（refrigerator_main-release.apk 10.4MB / "
              "dashboard_module-release.apk 8.8MB）安装运行截图见 "
              "screenshots/release_*.png；crash buffer 空；三模块 "
              "compileDebugKotlin + testDebugUnitTest 全绿（BUILD SUCCESSFUL）。")

    # ===== 第八部分 项目总结 =====
    heading(doc, "第八部分  项目总结", 1)
    heading(doc, "8.1 成果盘点", 2)
    para(doc, "两个独立 App + 一个共享 core 库；17 轮迭代、20 次规范提交"
              "（feat/fix/docs/refactor/chore，2026-10-09 至 12-11 贯穿全程）；"
              "任务书 20 项功能全部实现并验证（清单见 "
              "DELIVERY_FEATURES_ISSUES_HIGHLIGHTS.md）；文档体系 8 份与代码"
              "同步演进。")
    heading(doc, "8.2 不足与展望", 2)
    bullet(doc, "匹配是名称级（normalized_name 集合覆盖）而非语义级，"
                "\u201c土豆/马铃薯\u201d靠规范化兜底，覆盖面有限；可引入同义词库"
                "或嵌入模型。")
    bullet(doc, "在线源单一（TheMealDB，英文语料），中文菜谱搜索体验受限；"
                "可聚合多源并做翻译层。")
    bullet(doc, "趋势窗口固定 7 天、统计按条目数；可做成可配置窗口与按重量/"
                "金额的多口径统计。")
    bullet(doc, "无云同步与多设备；Release 测试包未开混淆（正式发包补 "
                "R8 规则）。展望：Hilt 简化注入、Coil 加载菜谱图片、Glance "
                "桌面小组件展示临期数。")
    heading(doc, "8.3 个人收获", 2)
    para(doc, "一是 MVVM 分层纪律：每层只做自己的事，错误在边界统一映射；"
              "二是协程与生命周期：WhileSubscribed、callbackFlow/awaitClose、"
              "作用域对称取消；三是跨进程数据共享的权限与降级设计；四是"
              "\u201c降级式设计\u201d思维——每个外部依赖（网络/权限/另一 App/"
              "存储）都先想失败路径；五是工程化习惯：多模块拆分、资源规范、"
              "文档与代码同轮提交。")

    # ===== 附录 =====
    heading(doc, "附录 A  环境与版本清单", 1)
    table(doc, ["组件", "版本", "组件", "版本"], [
        ["AGP", "8.13.2", "Room", "2.8.5"],
        ["Gradle", "8.13", "Navigation", "2.9.8"],
        ["Kotlin", "2.2.10", "Retrofit", "2.11.0"],
        ["KSP", "2.2.10-2.0.2", "OkHttp", "4.12.0"],
        ["Compose BOM", "2026.02.01", "Gson", "2.11.0"],
        ["WorkManager", "2.10.1", "DataStore", "1.1.7"],
        ["MPAndroidChart", "v3.1.0", "desugaring", "2.1.5"],
        ["minSdk", "24", "compileSdk", "36（minor 1）/ JVM 17"],
    ], widths=[3.6, 3.8, 3.6, 3.8])
    heading(doc, "附录 B  里程碑提交记录", 1)
    table(doc, ["日期", "提交", "内容"], [
        ["10-09", "468e72c", "Initial commit（仓库初始化）"],
        ["11-12", "80428d3…0cdd33c", "工程初始化、设计稿、导航、阿里云镜像、食材 CRUD"],
        ["11-13", "7f98b9e", "菜谱 CRUD"],
        ["11-14", "98465cd…843780b", "在线菜谱、智能匹配、保质期提醒、联调打磨"],
        ["11-15", "4836d3d…476bc31", "看板通道、统计饼图、CSV 导出"],
        ["11-21/22", "52c1988…e03b1d5", "设置/DataStore、看板趋势/刷新/缓存"],
        ["12-01", "827d8e1", "全项目重构：:core 抽取、资源统一"],
        ["12-02", "6487ecc", "交付文档与演示素材"],
        ["12-11", "ada2ad7", "答辩 PPT、问答卷、提交包清单"],
    ], widths=[2.2, 4.2, 8.4])
    heading(doc, "附录 C  交付物索引", 1)
    bullet(doc, "源码仓库：github.com/Tony-bit16/starkid（refrigerator_main/ "
                "dashboard_module/ core/ docs/ delivery/）。")
    bullet(doc, "Release APK：delivery/pack/apk/ 双包。")
    bullet(doc, "答辩材料：冰箱管家_答辩PPT.pptx、冰箱管家_答辩问答卷.docx、"
                "本文档。")
    bullet(doc, "演示脚本：docs/DELIVERY_DEMO_SCRIPTS.md（双 App 各 3 分钟分镜）。")
    bullet(doc, "过程文档：docs/ 下 REQUIREMENTS / ARCHITECTURE / DATA_MODEL / "
                "MVVM_LAYER_DESIGN / UI_PROTOTYPE / PROJECT_STRUCTURE / FEATURES "
                "/ CHANGELOG。")

    doc.save(OUT)
    # 自验
    d2 = Document(OUT)
    heads = sum(1 for p in d2.paragraphs if p.style.name.startswith("Heading"))
    print("saved:", OUT)
    print("paragraphs:", len(d2.paragraphs), "tables:", len(d2.tables),
          "headings:", heads, "images:",
          len(d2.inline_shapes))


if __name__ == "__main__":
    build()
