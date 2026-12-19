# -*- coding: utf-8 -*-
"""
冰箱管家开发文档生成脚本 v2
按照课程模板结构，用 python-docx 生成完整开发文档。
"""

from docx import Document
from docx.shared import Pt, Cm, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn, nsdecls
from docx.oxml import parse_xml
import os

OUTPUT_PATH = r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx"

# ── helpers ──────────────────────────────────────────────────────────────

def set_cell_shading(cell, color_hex):
    """Set cell background color."""
    shading = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{color_hex}"/>')
    cell._tc.get_or_add_tcPr().append(shading)

def set_run_font(run, name_cn="微软雅黑", name_en="Calibri", size=None, bold=False, color=None):
    run.font.name = name_en
    run._element.rPr.rFonts.set(qn('w:eastAsia'), name_cn)
    if size:
        run.font.size = Pt(size)
    run.bold = bold
    if color:
        run.font.color.rgb = RGBColor(*color)

def add_paragraph_cn(doc, text, style=None, alignment=None, space_after=None, space_before=None):
    p = doc.add_paragraph(style=style)
    if alignment is not None:
        p.alignment = alignment
    if space_after is not None:
        p.paragraph_format.space_after = Pt(space_after)
    if space_before is not None:
        p.paragraph_format.space_before = Pt(space_before)
    run = p.add_run(text)
    set_run_font(run, "微软雅黑", "Calibri", size=10.5)
    return p

def add_heading_cn(doc, text, level=1):
    h = doc.add_heading(text, level=level)
    for run in h.runs:
        set_run_font(run, "微软雅黑", "Calibri")
    return h

def add_code_block(doc, code_text):
    """Add a code block with Consolas font and light gray background."""
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(4)
    # Add shading to paragraph
    pPr = p._element.get_or_add_pPr()
    shading = parse_xml(f'<w:shd {nsdecls("w")} w:fill="F5F5F5" w:val="clear"/>')
    pPr.append(shading)
    run = p.add_run(code_text)
    run.font.name = "Consolas"
    run._element.rPr.rFonts.set(qn('w:eastAsia'), 'Consolas')
    run.font.size = Pt(9)
    return p

SCREENSHOT_DIR = r"D:\Fridge\screenshots"

def add_screenshot(doc, file_name, width_cm=7.2, caption=None):
    """Insert a centered app screenshot with an optional caption."""
    img_path = os.path.join(SCREENSHOT_DIR, file_name)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(2)
    run = p.add_run()
    if not os.path.exists(img_path):
        raise FileNotFoundError(f"screenshot not found: {img_path}")
    run.add_picture(img_path, width=Cm(width_cm))
    if caption:
        cp = doc.add_paragraph()
        cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cp.paragraph_format.space_after = Pt(6)
        cr = cp.add_run(caption)
        set_run_font(cr, "微软雅黑", "Calibri", size=9, color=(102, 102, 102))
    return p

def fill_image_cell(cell, file_name, width_cm=3.2):
    """Insert a screenshot into a table cell."""
    img_path = os.path.join(SCREENSHOT_DIR, file_name)
    if not os.path.exists(img_path):
        raise FileNotFoundError(f"screenshot not found: {img_path}")
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(img_path, width=Cm(width_cm))

def make_table(doc, headers, rows, col_widths=None):
    """Create a formatted table with header row."""
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = 'Table Grid'
    table.alignment = WD_TABLE_ALIGNMENT.CENTER

    # Header row
    for i, header in enumerate(headers):
        cell = table.rows[0].cells[i]
        cell.text = ""
        run = cell.paragraphs[0].add_run(header)
        set_run_font(run, "微软雅黑", "Calibri", size=10, bold=True, color=(255, 255, 255))
        cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_cell_shading(cell, "2F6B4F")

    # Data rows
    for r_idx, row_data in enumerate(rows):
        for c_idx, val in enumerate(row_data):
            cell = table.rows[r_idx + 1].cells[c_idx]
            text_val = str(val)
            if text_val.startswith("IMG:"):
                fill_image_cell(cell, text_val[4:])
            else:
                cell.text = ""
                run = cell.paragraphs[0].add_run(text_val)
                set_run_font(run, "微软雅黑", "Calibri", size=9.5)
            if r_idx % 2 == 1:
                set_cell_shading(cell, "F0F7F4")

    if col_widths:
        for i, w in enumerate(col_widths):
            for row in table.rows:
                row.cells[i].width = Cm(w)

    doc.add_paragraph()  # spacing after table
    return table


# ── main document generation ────────────────────────────────────────────

def generate():
    doc = Document()

    # Set default font
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Calibri'
    font.size = Pt(10.5)
    style.element.rPr.rFonts.set(qn('w:eastAsia'), '微软雅黑')

    # Page margins
    for section in doc.sections:
        section.top_margin = Cm(2.54)
        section.bottom_margin = Cm(2.54)
        section.left_margin = Cm(3.17)
        section.right_margin = Cm(3.17)

    # ════════════════════════════════════════════════════════════
    # COVER PAGE
    # ════════════════════════════════════════════════════════════
    doc.add_paragraph()
    title_p = doc.add_paragraph()
    title_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title_run = title_p.add_run("冰箱管家\n开发文档")
    set_run_font(title_run, "微软雅黑", "Calibri", size=28, bold=True, color=(47, 107, 79))

    doc.add_paragraph()

    # Cover info table (Table 0: 8 rows x 2 cols)
    cover_data = [
        ("课程名称", "Android 移动终端应用开发技术 / 移动互联网应用开发实战"),
        ("项目名称", "冰箱管家（主 App + 伴生看板模块）"),
        ("姓    名", "谢坤"),
        ("学    号", "202405100130"),
        ("班    级", "物联网241"),
        ("指导教师", "邱景"),
        ("提交日期", "2026年12月"),
        ("Git 仓库", "https://github.com/Tony-bit16/starkid"),
    ]
    cover_table = doc.add_table(rows=8, cols=2)
    cover_table.style = 'Table Grid'
    cover_table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, (label, value) in enumerate(cover_data):
        cell_l = cover_table.rows[i].cells[0]
        cell_r = cover_table.rows[i].cells[1]
        cell_l.text = ""
        cell_r.text = ""
        run_l = cell_l.paragraphs[0].add_run(label)
        set_run_font(run_l, "微软雅黑", "Calibri", size=12, bold=True)
        cell_l.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_cell_shading(cell_l, "E8F5E9")
        run_r = cell_r.paragraphs[0].add_run(value)
        set_run_font(run_r, "微软雅黑", "Calibri", size=12)
        cell_l.width = Cm(4)
        cell_r.width = Cm(10)

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 1: 需求分析
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "1  需求分析", level=1)

    add_heading_cn(doc, "1.1  项目背景与目标", level=2)
    add_paragraph_cn(doc,
        "随着生活节奏加快，家庭食材管理成为日常痛点：食材过期浪费、库存不清导致重复购买、"
        "不知道现有食材能做什么菜。市面上虽有部分食材管理 App，但普遍存在功能单一、缺乏菜谱联动、"
        "无跨设备数据共享等问题。"
    )
    add_paragraph_cn(doc,
        "本项目「冰箱管家」旨在提供一套完整的 Android 食材管理解决方案，核心目标包括："
    )
    bullets_11 = [
        "食材全生命周期管理：录入、分类、保质期跟踪、临期/过期提醒；",
        "智能菜谱推荐：基于现有库存自动匹配可制作菜谱，减少食材浪费；",
        "在线菜谱搜索：接入 HowToCook 开源中文菜谱库（GitHub 104K stars），支持关键词搜索与详情查看；",
        "伴生统计看板：独立 APK 通过 ContentProvider 只读访问主 App 数据，展示统计图表并支持 CSV 导出；",
        "优雅降级设计：通知权限、存储权限、跨 App 数据读取均提供无权限时的可用体验。",
    ]
    for b in bullets_11:
        p = doc.add_paragraph(b, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "1.2  功能需求", level=2)
    add_paragraph_cn(doc, "系统共包含 17 项功能需求（F-01 ~ F-17），全部已实现并通过验收。功能需求列表如下：")

    func_rows = [
        ("F-01", "食材管理", "食材的增删改查、分类筛选、搜索", "P0"),
        ("F-02", "保质期计算", "基于入库日期和保质期天数计算到期日与剩余天数", "P0"),
        ("F-03", "临期/过期状态", "新鲜(绿)、临期(橙,0~3天)、过期(红)三态标识", "P0"),
        ("F-04", "食材类型管理", "食材品类标准化，normalized_name 去重", "P0"),
        ("F-05", "菜谱管理", "本地菜谱的增删改查，关联食材清单", "P0"),
        ("F-06", "菜谱匹配推荐", "基于库存食材匹配菜谱，三级推荐排序", "P0"),
        ("F-07", "在线菜谱搜索", "HowToCook 中文菜谱库搜索，68道菜索引+12道离线兜底", "P1"),
        ("F-08", "在线菜谱详情", "jsDelivr CDN 获取 Markdown 详情，12道热门菜内置离线", "P1"),
        ("F-09", "本地中文索引搜索", "68 道菜 JSON 索引本地过滤，支持中文菜名/分类搜索，无需网络", "P1"),
        ("F-10", "临期提醒通知", "WorkManager 每日定时检查，推送临期/过期食材通知", "P1"),
        ("F-11", "设置管理", "DataStore 持久化用户偏好（提醒开关、提前天数等）", "P1"),
        ("F-12", "ContentProvider 数据通道", "signature 级权限只读暴露食材数据给看板", "P0"),
        ("F-13", "看板统计卡片", "总数、临期数、过期数三项核心指标", "P0"),
        ("F-14", "看板饼图", "MPAndroidChart 按分类展示食材分布", "P1"),
        ("F-15", "看板趋势图", "未来 7 天过期趋势折线图（按到期日分组统计）", "P1"),
        ("F-16", "CSV 导出", "UTF-8 BOM + CRLF，MediaStore 写入 Downloads/Fridge", "P1"),
        ("F-17", "手动刷新与缓存", "60秒进程级缓存 + 手动刷新绕过缓存", "P1"),
    ]
    make_table(doc, ["编号", "功能模块", "功能描述", "优先级"], func_rows, [1.5, 3, 8, 1.5])

    add_heading_cn(doc, "1.3  非功能需求", level=2)
    nfr_items = [
        "性能：页面首屏加载 < 500ms，列表滚动流畅（Compose LazyColumn）；",
        "安全：ContentProvider 使用 signature 级权限保护，不共享数据库文件；",
        "兼容性：minSdk 24（Android 7.0），compileSdk 36，支持主流机型；",
        "数据安全：Room 数据库不使用 fallbackToDestructiveMigration，保证升级不丢数据；",
        "代码质量：MVVM 分层清晰，纯函数业务逻辑可独立单元测试（32个JVM测试）；",
        "国际化准备：所有 UI 文案提取到 strings.xml（约 350 条），支持未来多语言扩展；",
        "包体积：Release APK 主 App 约 10MB，看板约 8.4MB（未开启代码混淆）。",
    ]
    for item in nfr_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "1.4  用户与使用场景", level=2)
    add_paragraph_cn(doc,
        "目标用户为家庭用户和个人用户，主要使用场景包括："
    )
    scenarios = [
        "日常采购后：扫描或手动录入新购食材，设置保质期；",
        "做饭前：查看「菜谱推荐」页面，根据现有库存选择可制作的菜品；",
        "想尝试新菜：在「在线搜索」页面搜索中文菜名，查看详细做法和食材清单；",
        "定期检查：收到临期提醒通知后，优先处理即将过期的食材；",
        "数据分析：打开伴生看板 App，查看食材分类分布和近期趋势，导出 CSV 做进一步分析。",
    ]
    for s in scenarios:
        p = doc.add_paragraph(s, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 2: 系统设计
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "2  系统设计", level=1)

    add_heading_cn(doc, "2.1  总体架构", level=2)
    add_paragraph_cn(doc,
        "系统采用 MVVM（Model-View-ViewModel）架构，结合 Jetpack Compose 声明式 UI 框架。"
        "整体分为两个独立 APK：主 App（refrigerator_main）和伴生看板 App（dashboard_module），"
        "通过 signature 级 ContentProvider 实现跨 App 只读数据共享。"
    )
    add_paragraph_cn(doc,
        "架构层次自上而下为：UI 层（Compose Screen + UiState）→ ViewModel 层（状态管理 + 协程调度）"
        "→ Repository 层（数据抽象 + 缓存策略）→ 数据源层（Room DAO / Retrofit API / ContentProvider）。"
        "Domain 层包含纯函数业务逻辑（RecipeMatcher、ExpiryCalculator），不依赖任何 Android 框架组件，"
        "可独立进行 JVM 单元测试。"
    )
    add_paragraph_cn(doc,
        "多模块 Gradle 项目结构：:core（共享工具库，含 ExpiryDates、ChartStyles、NetworkResult 等）、"
        ":refrigerator_main（主 App）、:dashboard_module（看板 App）。:core 被两个 App 模块共同依赖，"
        "确保保质期计算口径、图表样式、网络结果封装等在全项目统一。"
    )

    add_heading_cn(doc, "2.2  模块划分", level=2)
    modules = [
        (":core", "共享工具库", "ExpiryDates 保质期计算、ChartStyles 图表样式、NetworkResult 网络结果封装、"
         "DataErrorMapper 错误映射、DownloadFiles 文件下载、NumberFormats 数字格式化、FridgeBaseTheme 基础主题"),
        (":refrigerator_main", "主 App", "食材 CRUD、菜谱管理、在线搜索、临期提醒、设置、ContentProvider 数据暴露、"
         "MVVM 全套（9个 ViewModel + Repository + DAO）"),
        (":dashboard_module", "看板 App", "ContentResolver 数据读取、统计计算、饼图/趋势图、CSV 导出、"
         "60秒缓存 + 手动刷新、DashboardHomeViewModel"),
    ]
    make_table(doc, ["模块", "定位", "核心职责"], modules, [3, 2.5, 9])

    add_heading_cn(doc, "2.3  技术选型", level=2)
    tech_rows = [
        ("Kotlin", "开发语言", "Android 官方推荐，协程支持优秀，空安全"),
        ("Jetpack Compose", "UI 框架", "声明式 UI，状态驱动，减少样板代码"),
        ("Room", "本地数据库", "SQLite ORM，编译期校验，Flow/LiveData 集成"),
        ("Retrofit + OkHttp", "网络请求", "RESTful API 调用与超时配置；ScalarsConverter 拉取菜谱 Markdown，Gson 解析本地索引"),
        ("WorkManager", "后台任务", "可靠的定时任务调度，支持约束条件"),
        ("DataStore Preferences", "偏好存储", "替代 SharedPreferences，协程友好，类型安全"),
        ("Navigation Compose", "页面导航", "类型安全路由，深层链接支持"),
        ("MPAndroidChart", "图表库", "饼图/折线图，高度可定制，Android 原生"),
        ("ContentProvider", "跨 App 数据", "Android 标准 IPC 机制，signature 级权限保护"),
        ("Gradle Multi-module", "项目结构", "模块解耦，共享 :core 库，独立构建"),
    ]
    make_table(doc, ["技术", "用途", "选择理由"], tech_rows, [3.5, 3, 7.5])

    add_heading_cn(doc, "2.4  数据流与关键流程", level=2)
    add_paragraph_cn(doc, "食材管理数据流：", space_after=2)
    add_paragraph_cn(doc,
        "UI → IngredientViewModel → IngredientRepository → IngredientDao (Room) → SQLite。"
        "ViewModel 通过 StateFlow 向 UI 发射 Loading/Empty/Error/Success 四态；"
        "DAO 返回 Flow<List<Ingredient>> 实现实时响应式更新。"
    )
    add_paragraph_cn(doc, "跨 App 数据流（看板读取主 App 数据）：", space_after=2)
    add_paragraph_cn(doc,
        "DashboardHomeViewModel → DashboardRepository → DashboardIngredientSource (ContentResolver) "
        "→ IngredientContentProvider → Room DAO → MatrixCursor。"
        "Provider 注册 InvalidationTracker.Observer 监听 ingredients 表变更，"
        "通过 notifyChange 触发看板 ContentObserver 自动刷新。"
        "Repository 层维护 60 秒进程级缓存，手动刷新时 invalidateCache() 绕过缓存。"
    )
    add_paragraph_cn(doc, "在线菜谱搜索流程：", space_after=2)
    add_paragraph_cn(doc,
        "用户输入中文关键词 → 本地 JSON 索引（68道菜）按菜名/分类过滤匹配 → 点击菜谱后从 jsDelivr CDN "
        "获取 Markdown 详情 → 12道热门菜有内置离线兜底，其余走真实网络请求。"
    )

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 3: 数据库设计
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "3  数据库设计", level=1)

    add_heading_cn(doc, "3.1  ER 图描述", level=2)
    add_paragraph_cn(doc,
        "系统使用 Room 作为本地数据库 ORM，共 4 张表，实体关系如下："
    )
    er_items = [
        "ingredient_types (1) ──→ (N) ingredients：一个食材品类对应多条库存记录，外键 type_id 引用 ingredient_types.id，约束 RESTRICT（防止删除有库存的品类）；",
        "recipes (1) ──→ (N) recipe_ingredients ←── (1) ingredient_types：菜谱与食材品类通过中间表 recipe_ingredients 建立多对多关系，复合主键 (recipe_id, type_id)，菜谱侧 CASCADE 删除，品类侧 RESTRICT；",
        "所有时间字段使用 epoch millis (Long)，在展示时通过 ExpiryDates 转换为本地日历日。",
    ]
    for item in er_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "3.2  表结构", level=2)

    add_paragraph_cn(doc, "表 1：ingredient_types（食材品类表）", space_before=6)
    t1_rows = [
        ("id", "Long", "PK, AutoGenerate", "品类唯一标识"),
        ("name", "String", "NOT NULL", "品类显示名称"),
        ("normalized_name", "String", "UNIQUE INDEX, NOT NULL", "标准化名称（trim+小写），用于去重"),
        ("category", "String", "INDEX, NOT NULL", "分类标签（蔬菜/肉类/水果等）"),
        ("default_unit", "String", "NOT NULL", "默认计量单位（g/ml/个/包）"),
        ("created_at", "Long", "NOT NULL", "创建时间戳（epoch millis）"),
    ]
    make_table(doc, ["字段", "类型", "约束", "说明"], t1_rows, [3, 2, 3.5, 5.5])

    add_paragraph_cn(doc, "表 2：ingredients（食材库存表）", space_before=6)
    t2_rows = [
        ("id", "Long", "PK, AutoGenerate", "库存记录唯一标识"),
        ("type_id", "Long", "FK→ingredient_types.id, RESTRICT", "关联食材品类"),
        ("name", "String", "INDEX, NOT NULL", "食材名称"),
        ("category", "String", "INDEX, NOT NULL", "冗余分类（查询优化）"),
        ("stored_at", "Long", "INDEX, NOT NULL", "入库时间（当地日期00:00的时间戳）"),
        ("shelf_life_days", "Int", "NOT NULL", "保质期天数"),
        ("quantity", "Double", "NOT NULL", "数量"),
        ("unit", "String", "NOT NULL", "计量单位"),
    ]
    make_table(doc, ["字段", "类型", "约束", "说明"], t2_rows, [3, 2, 3.5, 5.5])

    add_paragraph_cn(doc, "表 3：recipes（菜谱表）", space_before=6)
    t3_rows = [
        ("id", "Long", "PK, AutoGenerate", "菜谱唯一标识"),
        ("name", "String", "INDEX, NOT NULL", "菜谱名称"),
        ("steps", "String", "NOT NULL", "制作步骤文本"),
    ]
    make_table(doc, ["字段", "类型", "约束", "说明"], t3_rows, [3, 2, 3.5, 5.5])

    add_paragraph_cn(doc, "表 4：recipe_ingredients（菜谱-食材关联表）", space_before=6)
    t4_rows = [
        ("recipe_id", "Long", "FK→recipes.id, CASCADE, PK", "关联菜谱"),
        ("type_id", "Long", "FK→ingredient_types.id, RESTRICT, PK", "关联食材品类"),
        ("quantity", "Double", "NOT NULL", "所需数量"),
        ("unit", "String", "NOT NULL", "计量单位"),
    ]
    make_table(doc, ["字段", "类型", "约束", "说明"], t4_rows, [3, 2, 3.5, 5.5])

    add_paragraph_cn(doc,
        "数据库版本迁移：v1→v2 迁移脚本创建 ingredient_types 表，从旧 ingredients 表提取品类数据，"
        "重建带外键的新表结构。禁止使用 fallbackToDestructiveMigration，确保用户数据在升级过程中不丢失。"
    )

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 4: 接口设计
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "4  接口设计", level=1)

    add_heading_cn(doc, "4.1  对外接口清单", level=2)
    add_paragraph_cn(doc,
        "本项目的对外接口主要为 ContentProvider（跨 App 数据共享）和 Retrofit API（在线菜谱搜索）。"
    )

    api_rows = [
        ("API-01", "GET", "content://com.fridge.main.provider/ingredients",
         "projection(可选)", "Cursor(_id,name,category,stored_at,shelf_life_days,quantity,unit)",
         "看板读取主App食材数据，需signature级权限"),
        ("API-02", "GET", "https://cdn.jsdelivr.net/gh/Anduin2017/HowToCook@master/.../{path}.md",
         "无", "Markdown 文本", "获取在线菜谱详情（jsDelivr CDN）"),
        ("API-03", "—", "本地 JSON 索引", "keyword(String)", "List<OnlineRecipe>",
         "本地搜索68道菜的索引，无需网络"),
    ]
    make_table(doc, ["编号", "方法", "URL/URI", "请求参数", "响应", "说明"], api_rows, [1.2, 1, 4, 2, 3, 3])

    add_heading_cn(doc, "4.2  请求响应与异常约定", level=2)
    add_paragraph_cn(doc, "ContentProvider 接口约定：")
    cp_items = [
        "权限：com.fridge.main.permission.READ_INGREDIENTS（signature 级），未授权调用抛出 SecurityException；",
        "URI 路径：仅支持 /ingredients，其他路径返回 null；",
        "Projection：仅允许契约定义的列（_id, type_id, name, category, stored_at, shelf_life_days, quantity, unit），未知列抛出 IllegalArgumentException；",
        "写入操作：insert/update/delete/bulkInsert 一律返回 null/0，静默拒绝，不抛异常；",
        "变更通知：Room InvalidationTracker 监听 ingredients 表，变更后 notifyChange 通知 ContentObserver。",
    ]
    for item in cp_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_paragraph_cn(doc, "网络接口异常处理：", space_before=6)
    add_paragraph_cn(doc,
        "所有网络请求通过 NetworkResult<T> 密封类封装：Success(data)、Error(message, cause)。"
        "BaseRemoteDataSource 统一捕获 IOException/HttpException，通过 DataErrorMapper 转换为用户可读的错误信息。"
        "在线菜谱搜索失败时，12道热门菜有内置离线兜底数据，保证基本可用性。"
    )

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 5: 关键功能实现
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "5  关键功能实现", level=1)

    # 5.1 保质期计算
    add_heading_cn(doc, "5.1  保质期计算引擎", level=2)
    add_paragraph_cn(doc,
        "保质期计算是全项目的核心基础能力，被主 App 展示、通知巡检、看板统计三个场景复用。"
        "算法统一收敛在 :core 模块的 ExpiryDates 对象中，确保全项目口径一致。"
    )
    add_paragraph_cn(doc, "设计要点：")
    exp_points = [
        "入库时间保存为「当地日期 00:00」的 epoch millis 时间戳，避免时分秒干扰；",
        "到期日 = 入库日（LocalDate）+ 保质期天数，使用 LocalDate.plusDays() 保证日历日语义；",
        "剩余天数 = ChronoUnit.DAYS.between(today, expiryDate)，禁止用毫秒除法（夏令时切换日只有23小时会少算一天）；",
        "状态判定：daysLeft > 3 → 新鲜(FRESH)，0 ≤ daysLeft ≤ 3 → 临期(EXPIRING)，daysLeft < 0 → 过期(EXPIRED)。",
    ]
    for pt in exp_points:
        p = doc.add_paragraph(pt, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_paragraph_cn(doc, "核心代码（ExpiryDates.kt）：", space_before=6)
    add_code_block(doc, """object ExpiryDates {
    const val DEFAULT_WARNING_DAYS = 3

    fun localDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    fun expiryDate(storedAt: Long, shelfLifeDays: Int, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        localDate(storedAt, zoneId).plusDays(shelfLifeDays.toLong())

    fun daysLeft(storedAt: Long, shelfLifeDays: Int, today: LocalDate = LocalDate.now(),
                 zoneId: ZoneId = ZoneId.systemDefault()): Int =
        ChronoUnit.DAYS.between(today, expiryDate(storedAt, shelfLifeDays, zoneId)).toInt()

    fun isExpiringSoon(daysLeft: Int, warningDays: Int = DEFAULT_WARNING_DAYS): Boolean =
        daysLeft in 0..warningDays.coerceAtLeast(0)

    fun isExpired(daysLeft: Int): Boolean = daysLeft < 0
}""")
    add_screenshot(doc, "shot_list.png", width_cm=7.0, caption="图 5-1  食材列表页（新鲜 / 临期状态标识）")

    # 5.2 菜谱匹配算法
    add_heading_cn(doc, "5.2  菜谱匹配推荐算法", level=2)
    add_paragraph_cn(doc,
        "菜谱匹配是纯函数算法，不依赖 Room Entity、DAO 或 UI 模型，可独立进行 JVM 单元测试。"
        "匹配口径：只判断食材品类「是否有库存」，不比较数量是否足够。"
    )
    add_paragraph_cn(doc, "排序规则：完全可制作 > 缺少1种食材 > 缺少多种食材（缺越少越靠前）> 同等级按菜名排序。")
    add_paragraph_cn(doc, "核心代码（RecipeMatcher.kt）：", space_before=6)
    add_code_block(doc, """object RecipeMatcher {
    fun matchAll(recipes: List<MatchableRecipe>, availableTypeIds: Set<Long>,
                 availableNames: Set<String> = emptySet()): List<RecipeMatchResult> {
        val normalizedNames = availableNames.mapTo(mutableSetOf(), ::normalizeName)
        return recipes
            .map { evaluateInternal(it, availableTypeIds, normalizedNames) }
            .sortedWith(
                compareBy<RecipeMatchResult> { it.level.ordinal }
                    .thenBy { if (it.totalCount == 0) Int.MAX_VALUE else it.missingIngredients.size }
                    .thenBy { it.recipeName },
            )
    }

    private fun evaluateInternal(recipe: MatchableRecipe, availableTypeIds: Set<Long>,
                                  normalizedNames: Set<String>): RecipeMatchResult {
        fun isAvailable(ing: MatchableIngredient): Boolean =
            ing.typeId in availableTypeIds || normalizeName(ing.name) in normalizedNames
        val available = recipe.ingredients.filter(::isAvailable).map { it.name }
        val missing = recipe.ingredients.filterNot(::isAvailable).map { it.name }
        val level = when {
            recipe.ingredients.isEmpty() -> RecipeMatchLevel.MISSING_MANY
            missing.isEmpty() -> RecipeMatchLevel.FULLY_COOKABLE
            missing.size == 1 -> RecipeMatchLevel.MISSING_ONE
            else -> RecipeMatchLevel.MISSING_MANY
        }
        return RecipeMatchResult(recipe.id, recipe.name, level, available, missing)
    }
}""")
    add_screenshot(doc, "recommend_cn.png", width_cm=7.0, caption="图 5-2  菜谱推荐页（按现有库存匹配）")

    # 5.3 在线菜谱搜索
    add_heading_cn(doc, "5.3  在线菜谱搜索", level=2)
    add_paragraph_cn(doc,
        "在线搜索接入 HowToCook 开源中文菜谱库（GitHub 104K stars，Unlicense 协议）。"
        "架构设计为「本地索引 + CDN 详情」两层模式："
    )
    search_points = [
        "本地 JSON 索引包含 68 道菜的元数据（名称、分类、路径），搜索在本地完成，无需网络；",
        "详情获取通过 jsDelivr CDN 拉取 GitHub 上的 Markdown 文件；",
        "12 道热门菜（红烧肉、宫保鸡丁、西红柿炒鸡蛋等）内置离线 Markdown 兜底，网络不可用时仍可查看详情；",
        "菜谱详情返回中文食材清单与分步做法，解析自 HowToCook 的 Markdown 文档，界面标注「HowToCook 开源中文菜谱」来源。",
    ]
    for pt in search_points:
        p = doc.add_paragraph(pt, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)
    add_screenshot(doc, "fix_card3.png", width_cm=7.0, caption="图 5-3  在线搜索页（中文关键词本地搜索）")
    add_screenshot(doc, "x2.png", width_cm=7.0, caption="图 5-4  在线菜谱详情页（联网获取 Markdown 并解析为食材与步骤）")

    # 5.4 临期提醒通知
    add_heading_cn(doc, "5.4  临期提醒通知", level=2)
    add_paragraph_cn(doc,
        "使用 WorkManager 实现每日定时巡检，即使 App 不在前台也能可靠触发。"
        "通知内容包含临期和过期食材的具体数量和名称摘要。"
    )
    notify_points = [
        "ExpiryCheckWorker 继承 CoroutineWorker，在 doWork() 中查询所有食材并计算剩余天数；",
        "通过 NotificationCompat 构建通知，点击跳转到食材列表页；",
        "POST_NOTIFICATIONS 权限未授予时，WorkManager 仍然执行巡检但不发通知，用户可在设置页手动查看；",
        "DataStore 持久化用户的提醒开关和提前天数偏好，Worker 读取最新配置后再判断是否发送。",
    ]
    for pt in notify_points:
        p = doc.add_paragraph(pt, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)
    add_screenshot(doc, "notification_cn.png", width_cm=7.0, caption="图 5-5  通知栏临期提醒（合并展示数量、名称与到期天数）")

    # 5.x 难点与解决
    add_heading_cn(doc, "5.5  难点与解决", level=2)
    difficulty_rows = [
        ("夏令时日期计算偏差", "直接用毫秒差除以86400000，夏令时切换日少算一天",
         "统一使用 java.time.LocalDate + ChronoUnit.DAYS 做日历日运算，所有日期计算收敛到 ExpiryDates",
         "跨时区/夏令时场景下日期计算准确，32个单元测试覆盖"),
        ("ContentProvider 同步API与Room异步矛盾", "Provider.query 是同步Binder调用，Room DAO 返回 suspend/Flow",
         "runBlocking(Dispatchers.IO) 桥接同步/异步，IO线程执行查询避免阻塞主线程",
         "看板查询延迟 < 50ms，不影响UI流畅度"),
        ("Room 变更不自动通知 ContentResolver", "看板 ContentObserver 收不到主App数据变更",
         "Provider.onCreate 注册 InvalidationTracker.Observer，表失效时 notifyChange 转发",
         "主App增删改食材后看板自动刷新，无需重启"),
        ("手动刷新进度条一闪而过", "本地Provider查询太快(<10ms)，用户感知不到刷新反馈",
         "MIN_REFRESH_MS = 450ms，isRefreshing 状态下 delay 保证最短展示时间",
         "用户体验一致，刷新操作有明确视觉反馈"),
        ("CSV导出编码兼容Excel", "Excel打开UTF-8 CSV乱码",
         "写入 UTF-8 BOM (EF BB BF) + CRLF 换行，MediaStore 写入 Downloads/Fridge 目录",
         "Windows/macOS Excel 直接打开无乱码"),
    ]
    make_table(doc, ["难点", "现象", "解决思路", "结果"], difficulty_rows, [2.5, 3, 4.5, 4])

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 6: 伴生模块设计（重点章节）
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "6  伴生模块设计", level=1)
    add_paragraph_cn(doc,
        "本章详细介绍伴生统计看板模块的设计与实现。作为 1 学分课程的重点考核内容，"
        "看板模块是一个独立 APK，通过 Android ContentProvider 机制与主 App 进行跨进程数据通信，"
        "展示了 Android 平台级数据共享的完整实践。"
    )

    add_heading_cn(doc, "6.1  模块定位与主 App 关系", level=2)
    add_paragraph_cn(doc,
        "伴生看板模块（dashboard_module）定位为「主 App 的数据可视化延伸」。"
        "它与主 App 的关系遵循以下原则："
    )
    rel_items = [
        "独立 APK：单独安装、单独卸载，不与主 App 耦合发布；",
        "只读访问：通过 ContentProvider 只读取食材数据，绝不修改主 App 数据库；",
        "signature 级权限：只有使用相同签名密钥的 App 才能读取 Provider，防止第三方窃取数据；",
        "优雅降级：主 App 未安装或未授权时，看板显示友好的错误提示而非崩溃；",
        "共享 :core 库：保质期计算、图表样式等基础能力复用 :core 模块，保证口径一致。",
    ]
    for item in rel_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "6.2  实现要点", level=2)

    add_paragraph_cn(doc, "6.2.1  ContentProvider 数据通道", space_before=4)
    add_paragraph_cn(doc,
        "主 App 的 IngredientContentProvider 是整个跨 App 数据通道的核心。"
        "它实现了 Android ContentProvider 的标准接口，但只开放 query 操作："
    )
    add_code_block(doc, """class IngredientContentProvider : ContentProvider() {
    // Room 表失效 → ContentResolver 通知转发
    private val ingredientTableObserver = object : InvalidationTracker.Observer("ingredients") {
        override fun onInvalidated(tables: Set<String>) {
            context?.contentResolver?.notifyChange(IngredientProviderContract.CONTENT_URI, null)
        }
    }

    override fun onCreate(): Boolean {
        runCatching {
            (context?.applicationContext as? FridgeApplication)
                ?.database?.invalidationTracker?.addObserver(ingredientTableObserver)
        }
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, ...): Cursor? {
        // 1. URI 路径校验
        // 2. signature 级权限二次校验
        // 3. runBlocking(Dispatchers.IO) 桥接 Room 异步查询
        // 4. MatrixCursor 组装结果 + setNotificationUri
        val ingredients = runBlocking(Dispatchers.IO) { app.database.ingredientDao().findAll() }
        return MatrixCursor(requestedColumns.toTypedArray(), ingredients.size).apply {
            ingredients.forEach { addRow(it.toRow(requestedColumns)) }
            setNotificationUri(appContext.contentResolver, CONTENT_URI)
        }
    }

    // 只读：写入操作一律静默拒绝
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, ...): Int = 0
    override fun update(uri: Uri, ...): Int = 0
}""")

    add_paragraph_cn(doc, "6.2.2  三层刷新与缓存机制", space_before=6)
    add_paragraph_cn(doc,
        "看板的数据刷新采用三层机制，兼顾实时性和性能："
    )
    cache_items = [
        "第一层 — ContentObserver 自动刷新：Provider 的 InvalidationTracker 监听到 Room 表变更后，"
        "通过 notifyChange 触发看板的 ContentObserver，callbackFlow 自动重新查询。这是被动推送，零延迟；",
        "第二层 — 60秒进程级缓存：DefaultDashboardRepository 维护 CacheEntry(ingredients, savedAtMillis)，"
        "TTL 60秒内重复查询直接返回缓存。使用 System.nanoTime() 单调时钟，不受用户调整系统时间影响；",
        "第三层 — 手动刷新：用户下拉刷新时，invalidateCache() 清空缓存 + retrySignal 递增触发 flatMapLatest 重新订阅，"
        "强制走 Provider 查询。MIN_REFRESH_MS = 450ms 保证进度条最短可见时间。",
    ]
    for item in cache_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_paragraph_cn(doc, "核心代码（DashboardRepository.kt）：", space_before=6)
    add_code_block(doc, """class DefaultDashboardRepository(private val client: DashboardIngredientSource) : DashboardRepository {
    @Volatile private var cache: CacheEntry? = null

    override suspend fun loadIngredients(forceRefresh: Boolean): Result<List<DashboardIngredient>> {
        if (!forceRefresh) {
            cache?.takeIf { isFresh(it) }?.let { return Result.success(it.ingredients) }
        }
        val result = client.loadIngredients()
        result.onSuccess { cache = CacheEntry(it, nowMillis()) }
              .onFailure { cache = null }  // 失败清缓存，避免下次显示旧数据
        return result
    }

    override fun observeIngredients(): Flow<Result<List<DashboardIngredient>>> = flow {
        emit(loadIngredients())
        emitAll(client.observeIngredientChanges().map { loadIngredients(forceRefresh = true) })
    }

    private fun isFresh(entry: CacheEntry): Boolean = nowMillis() - entry.savedAtMillis < 60_000L
    private fun nowMillis(): Long = System.nanoTime() / 1_000_000  // 单调时钟
}""")

    add_paragraph_cn(doc, "6.2.3  统计计算与图表渲染", space_before=6)
    add_paragraph_cn(doc,
        "DashboardStatsCalculator 是纯函数计算器，接收 List<DashboardIngredient> 输出 DashboardStats。"
        "计算在 Dispatchers.Default 线程执行，不阻塞 UI。统计指标包括："
    )
    stats_items = [
        "总食材数、临期数、过期数（三项核心指标卡片）；",
        "按 category 分组的食材数量分布（饼图数据源）；",
        "未来 7 天每天的到期食材数量（趋势折线图数据源，按到期日期分组统计，无到期条目补 0）。",
    ]
    for item in stats_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)
    add_paragraph_cn(doc,
        "图表使用 MPAndroidChart 库渲染，ChartStyles 在 :core 模块统一定义配色和样式，"
        "保证主 App 和看板图表风格一致。"
    )

    add_paragraph_cn(doc, "6.2.4  CSV 导出工程细节", space_before=6)
    csv_items = [
        "编码：UTF-8 BOM (EF BB BF) 前缀，确保 Windows Excel 正确识别编码；",
        "换行：CRLF (\\r\\n)，符合 RFC 4180 标准；",
        "存储：MediaStore.Downloads API 写入 Downloads/Fridge/ 目录，兼容 Android 10+ Scoped Storage；",
        "文件名：fridge_inventory_yyyyMMdd_HHmmss.csv，避免覆盖历史导出；",
        "异常处理：CsvExportException 密封类区分 Permission/StorageFull/Write 三种错误，UI 展示对应提示；",
        "导出前强制 forceRefresh=true 重新查询 Provider，避免导出页面旧快照。",
    ]
    for item in csv_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "6.3  与主 App 的数据打通", level=2)
    add_paragraph_cn(doc, "数据打通的完整链路如下：")
    add_paragraph_cn(doc,
        "1. 主 App 写入 Room → InvalidationTracker 触发 Observer → notifyChange(CONTENT_URI)\n"
        "2. 看板 ContentObserver 收到通知 → callbackFlow 发射信号 → flatMapLatest 重新订阅\n"
        "3. DashboardRepository.loadIngredients(forceRefresh=true) → ContentResolver.query()\n"
        "4. IngredientContentProvider.query() → runBlocking(IO) → DAO.findAll() → MatrixCursor\n"
        "5. DashboardIngredientSource 解析 Cursor → List<DashboardIngredient>\n"
        "6. DashboardStatsCalculator.calculate() → DashboardStats → UI 更新"
    )
    add_paragraph_cn(doc,
        "这条链路的关键设计决策：Provider 不共享数据库文件（安全隔离）、"
        "MatrixCursor 而非直接暴露 Room Cursor（解耦）、signature 级权限（防第三方窃取）、"
        "InvalidationTracker 而非轮询（高效实时）。"
    )
    add_screenshot(doc, "dashboard_with_data.png", width_cm=7.0, caption="图 6-1  看板主页（统计卡片、分类饼图与未来 7 天过期趋势）")

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 7: 界面设计
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "7  界面设计", level=1)

    add_heading_cn(doc, "7.1  页面清单", level=2)
    page_rows = [
        ("食材列表页", "底部Tab-食材库", "食材列表、分类筛选、搜索、新增入口", "IMG:shot_list.png"),
        ("食材详情页", "列表点击跳转", "食材详细信息、保质期状态、编辑/删除", "IMG:simp_test.png"),
        ("新增/编辑食材页", "列表FAB/详情编辑", "表单录入食材信息、类型选择、日期选择", "IMG:simp_test2.png"),
        ("菜谱列表页", "底部Tab-菜谱库", "本地菜谱列表、匹配推荐排序、新增入口", "IMG:fix_card2.png"),
        ("菜谱详情页", "列表点击跳转", "菜谱步骤、食材清单、已有/缺少状态", "IMG:recipe_detail_cn.png"),
        ("新增/编辑菜谱页", "列表FAB/详情编辑", "菜谱名称、步骤编辑、食材关联", "IMG:recipe_add.png"),
        ("在线搜索页", "底部Tab-在线搜索", "搜索框、热门推荐、搜索结果列表", "IMG:fix_card3.png"),
        ("在线菜谱详情页", "搜索结果点击", "Markdown 渲染的菜谱详情", "IMG:x2.png"),
        ("设置页", "顶栏设置按钮", "提醒开关、提前天数、关于入口", "IMG:settings_screen.png"),
        ("关于页", "设置页跳转", "版本号、功能说明、数据边界", "IMG:about_cn.png"),
        ("看板主页", "看板App首页", "统计卡片、饼图、趋势图、刷新/导出按钮", "IMG:dashboard_with_data.png"),
        ("看板导出确认", "导出按钮触发", "导出进度、成功/失败提示、文件路径", "IMG:dash_exp3.png"),
    ]
    make_table(doc, ["页面", "入口", "功能", "截图"], page_rows, [3, 3, 5, 3])

    add_heading_cn(doc, "7.2  交互与状态说明", level=2)
    add_paragraph_cn(doc, "全局交互规范：")
    ui_items = [
        "统一四态模式：每个数据页面都实现 Loading / Empty / Error / Success 四种状态，保证一致的加载体验；",
        "视觉规范：水平边距 16dp，圆角 6/10/14/18/24dp 梯度，主色 #2F6B4F（绿），强调色 #D9822B（橙），错误色 #BA1A1A（红）；",
        "导航：3个底部 Tab（食材库/菜谱库/在线搜索），详情页使用 TopAppBar + 返回按钮；",
        "权限降级：通知权限未授予 → 隐藏通知设置项但保留巡检功能；存储权限未授予 → CSV 导出显示权限引导；"
        "跨App权限未授予 → 看板显示「需要安装主App并授权」提示。",
    ]
    for item in ui_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 8: 测试
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "8  测试", level=1)

    add_heading_cn(doc, "8.1  测试环境", level=2)
    env_items = [
        "开发环境：Android Studio AI-261.23567.138、JDK 21（JBR 21.0.10）、AGP 8.13.2、Gradle 8.13、Kotlin 2.2.10；",
        "测试设备：Android Studio 模拟器 Pixel 7（x86_64，Android API 37 系统镜像）；",
        "单元测试：JUnit 4.13.2 + kotlinx-coroutines-test，32 个 JVM 测试用例；",
        "构建验证：assembleRelease 构建成功并在模拟器安装运行，32 个单元测试全部通过。",
    ]
    for item in env_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_heading_cn(doc, "8.2  测试用例与结果", level=2)
    test_rows = [
        ("TC-01", "食材CRUD", "新增→查询→修改→删除食材", "各操作成功，列表实时更新", "通过", "✅"),
        ("TC-02", "保质期计算", "设置storedAt和shelfLifeDays，验证expiryDate和daysLeft", "日期计算正确，夏令时场景无误", "通过", "✅"),
        ("TC-03", "三态标识", "分别测试新鲜/临期/过期食材的颜色和文字", "绿色/橙色/红色正确显示", "通过", "✅"),
        ("TC-04", "菜谱匹配", "准备3种食材，匹配含2/3/4种食材的菜谱", "FULLY_COOKABLE/MISSING_ONE/MISSING_MANY排序正确", "通过", "✅"),
        ("TC-05", "在线搜索", "搜索「清蒸鲈鱼」，点击查看详情（联网加载）", "搜索结果正确，中文食材与步骤解析正常", "通过", "✅"),
        ("TC-06", "离线兜底", "断网后搜索并查看12道热门菜详情", "离线内容正常显示", "通过", "✅"),
        ("TC-07", "临期通知", "设置临期食材，等待Worker触发", "通知栏显示正确的临期提醒", "通过", "✅"),
        ("TC-08", "看板数据读取", "安装看板App，查看统计数据", "与主App数据一致", "通过", "✅"),
        ("TC-09", "看板自动刷新", "主App新增食材，观察看板", "看板自动更新，无需重启", "通过", "✅"),
        ("TC-10", "CSV导出", "点击导出，用Excel打开文件", "编码正确，数据完整，无乱码", "通过", "✅"),
        ("TC-11", "权限降级", "撤销通知权限后使用App", "功能正常，无崩溃", "通过", "✅"),
        ("TC-12", "数据库升级", "从v1升级到v2", "数据完整迁移，无丢失", "通过", "✅"),
    ]
    make_table(doc, ["编号", "测试项", "步骤", "预期", "实际", "结果"], test_rows, [1.2, 2, 3.5, 3, 2.5, 1])

    add_heading_cn(doc, "8.3  问题记录与修复", level=2)
    issue_items = [
        "Issue-01：中文菜谱路径导航失败 — 详情路由直接拼接菜谱 path，路径中的「/」被当作路由分隔符，报 Navigation destination ... cannot be found；修复：导航参数使用 URLEncoder/URLDecoder 编解码；",
        "Issue-02：菜谱列表重复 key 崩溃 — 索引中两条菜谱共用同一 path，LazyColumn 报 IllegalArgumentException: Key ... was already used；修复：索引去重并清理重复条目；",
        "Issue-03：离线菜谱副本加载失败 — aapt2 重编码中文资源文件名，APK 内文件名与运行期 UTF-8 名称不一致；修复：内置菜谱统一改用 ASCII 编号（r0001.md 等）；",
        "Issue-04：HowToCook 解析结果为空 — 解析器只识别「步骤/做法」，而源文档使用「操作」「计算」段落，食材用量全部回退为「适量」；修复：扩展解析器标题匹配并由「计算」段回填用量；",
        "Issue-05：GitHub 原始地址 HTTPS 读取超时 — 改用 jsDelivr CDN（gcore.jsdelivr.net）并设置连接/读写超时，同时保留 12 道热门菜内置兜底。",
    ]
    for item in issue_items:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 9: 总结与展望
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "9  总结与展望", level=1)

    add_paragraph_cn(doc, "9.1  项目成果", space_after=2)
    achievements = [
        "完成了冰箱管家主 App 的全部 17 项功能需求，涵盖食材管理、菜谱推荐、在线搜索、临期提醒四大核心场景；",
        "实现了独立的伴生统计看板模块，通过 ContentProvider 跨 App 数据通道展示了 Android 平台级 IPC 实践；",
        "构建了完整的多模块 Gradle 项目（:core + :refrigerator_main + :dashboard_module），代码结构清晰可维护；",
        "编写了 32 个 JVM 单元测试，覆盖了保质期计算、菜谱匹配、统计计算、CSV 格式化等核心纯函数逻辑；",
        "Release APK 体积控制在合理范围（主 App 约 10MB，看板约 8.4MB，未开启代码混淆）。",
    ]
    for item in achievements:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_paragraph_cn(doc, "9.2  不足与展望", space_before=6, space_after=2)
    outlook = [
        "图片支持：当前食材和菜谱均为纯文本，未来可接入 CameraX 拍照识别食材、Glide 加载菜谱图片；",
        "云端同步：当前数据仅存储在本地 Room，未来可通过 Firebase/Firestore 实现多设备同步；",
        "更丰富的图表：看板目前仅饼图和折线图，可增加柱状图（按保质期分布）、热力图（按月消耗趋势）；",
        "AI 推荐：接入 LLM API，根据库存食材和用户偏好智能生成菜谱建议；",
        "Widget 桌面小组件：在桌面直接展示临期食材数量和今日推荐菜谱；",
        "单元测试覆盖率提升：当前覆盖了核心纯函数，UI 测试和集成测试有待补充。",
    ]
    for item in outlook:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    add_paragraph_cn(doc, "9.3  个人学习收获", space_before=6, space_after=2)
    learning = [
        "深入理解了 MVVM 架构在 Jetpack Compose 项目中的实践，掌握了 StateFlow + UiState 的状态管理模式；",
        "学会了 Android ContentProvider 跨 App 数据共享的完整实现，包括权限控制、变更通知、同步/异步桥接；",
        "掌握了 Room 数据库的设计与迁移，理解了外键约束、索引优化、InvalidationTracker 的使用场景；",
        "实践了 Kotlin 协程在多层架构中的正确使用方式，包括 Dispatchers 选择、viewModelScope 生命周期管理；",
        "体会到了纯函数业务逻辑的价值——可独立测试、可跨模块复用、不依赖框架的生命周期。",
    ]
    for item in learning:
        p = doc.add_paragraph(item, style='List Bullet')
        for run in p.runs:
            set_run_font(run, "微软雅黑", "Calibri", size=10.5)

    doc.add_page_break()

    # ════════════════════════════════════════════════════════════
    # CHAPTER 10: 参考文献与附录
    # ════════════════════════════════════════════════════════════
    add_heading_cn(doc, "10  参考文献与附录", level=1)

    add_heading_cn(doc, "10.1  参考文献", level=2)
    refs = [
        "[1] Android Developers. Jetpack Compose Documentation. https://developer.android.com/jetpack/compose",
        "[2] Android Developers. Room Persistence Library. https://developer.android.com/training/data-storage/room",
        "[3] Android Developers. ContentProvider Basics. https://developer.android.com/guide/topics/providers/content-provider-basics",
        "[4] Anduin2017. HowToCook - 程序员在家做饭方法指南. GitHub, Unlicense. https://github.com/Anduin2017/HowToCook",
        "[5] PhilJay. MPAndroidChart. GitHub, Apache 2.0. https://github.com/PhilJay/MPAndroidChart",
        "[6] JetBrains. Kotlin Coroutines Guide. https://kotlinlang.org/docs/coroutines-guide.html",
        "[7] Google. WorkManager Documentation. https://developer.android.com/topic/libraries/architecture/workmanager",
        "[8] Google. DataStore Preferences. https://developer.android.com/topic/libraries/architecture/datastore",
    ]
    for ref in refs:
        add_paragraph_cn(doc, ref, space_after=2)

    add_heading_cn(doc, "10.2  附录 A：环境与版本", level=2)
    ver_rows = [
        ("AGP", "8.13.2"),
        ("Gradle", "8.13"),
        ("Kotlin", "2.2.10"),
        ("KSP", "2.2.10-2.0.2"),
        ("Compose BOM", "2026.02.01"),
        ("Room", "2.8.5"),
        ("Retrofit", "2.11.0"),
        ("OkHttp", "4.12.0"),
        ("Gson", "2.11.0"),
        ("WorkManager", "2.10.1"),
        ("DataStore", "1.1.7"),
        ("Navigation Compose", "2.9.8"),
        ("MPAndroidChart", "v3.1.0"),
        ("minSdk", "24"),
        ("compileSdk", "36"),
        ("JVM Target", "17"),
        ("Desugaring", "2.1.5"),
    ]
    make_table(doc, ["组件", "版本"], ver_rows, [5, 5])

    add_heading_cn(doc, "10.3  附录 B：交付物清单", level=2)
    delivery_rows = [
        ("冰箱管家_开发文档.pdf / .docx", "本文档"),
        ("refrigerator_main-release.apk", "主 App Release 安装包（约 10MB）"),
        ("dashboard_module-release.apk", "看板 App Release 安装包（约 8.4MB）"),
        ("GIT_LOG_APPENDIX.md", "Git 提交日志附录"),
        ("源代码", "GitHub: https://github.com/Tony-bit16/starkid"),
    ]
    make_table(doc, ["文件", "说明"], delivery_rows, [6, 8])

    # ── Save ────────────────────────────────────────────────────
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    doc.save(OUTPUT_PATH)
    print(f"[OK] Document generated: {OUTPUT_PATH}")


if __name__ == "__main__":
    generate()
