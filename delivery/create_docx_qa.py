# -*- coding: utf-8 -*-
"""生成《冰箱管家》答辩问答卷（.docx）。"""
import os
from docx import Document
from docx.shared import Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "冰箱管家_代码问答卷.docx")

GREEN = RGBColor(0x2F, 0x6B, 0x4F)
ORANGE = RGBColor(0xD9, 0x82, 0x2B)
DARK = RGBColor(0x33, 0x33, 0x33)
GRAY = RGBColor(0x66, 0x66, 0x66)
FONT = "微软雅黑"

doc = Document()

# 全局中文字体
style = doc.styles["Normal"]
style.font.name = FONT
style.font.size = Pt(11)
style.font.color.rgb = DARK
_rpr = style.element.get_or_add_rPr()
_rfonts = _rpr.get_or_add_rFonts()
_rfonts.set(qn("w:eastAsia"), FONT)
_rfonts.set(qn("w:ascii"), FONT)
_rfonts.set(qn("w:hAnsi"), FONT)

def set_ea(run):
    run.font.name = FONT
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = rPr.makeelement(qn("w:rFonts"), {})
        rPr.append(rFonts)
    rFonts.set(qn("w:eastAsia"), FONT)

def para(text, size=11, bold=False, color=DARK, align=None, space_after=6):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    r = p.add_run(text)
    r.font.size = Pt(size)
    r.font.bold = bold
    r.font.color.rgb = color
    set_ea(r)
    return p

def heading(text, level=1):
    p = doc.add_paragraph(style=f"Heading {level}")
    r = p.add_run(text)
    r.font.color.rgb = GREEN if level == 1 else ORANGE
    r.font.size = Pt(16 if level == 1 else 13)
    r.font.bold = True
    set_ea(r)
    return p

def qa(idx, question, answer_points, code_ref=None):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(f"Q{idx}　{question}")
    r.font.size = Pt(12.5)
    r.font.bold = True
    r.font.color.rgb = GREEN
    set_ea(r)
    for pt in answer_points:
        pp = doc.add_paragraph()
        pp.paragraph_format.left_indent = Cm(0.6)
        pp.paragraph_format.space_after = Pt(2)
        rr = pp.add_run("· " + pt)
        rr.font.size = Pt(11)
        set_ea(rr)
    if code_ref:
        pp = doc.add_paragraph()
        pp.paragraph_format.left_indent = Cm(0.6)
        pp.paragraph_format.space_after = Pt(4)
        rr = pp.add_run("关键代码：" + code_ref)
        rr.font.size = Pt(10)
        rr.font.italic = True
        rr.font.color.rgb = GRAY
        set_ea(rr)

# ===== 封面区 =====
para("冰箱管家 —— 代码问答卷", 22, True, GREEN, WD_ALIGN_PARAGRAPH.CENTER, 4)
para("基于 Android 原生的食材管理与数据看板系统（主 App + 伴生看板双 APK）", 12, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER, 4)
para("姓名：谢坤　学号：202405100130　班级：物联网241　指导教师：邱景", 11, False, DARK, WD_ALIGN_PARAGRAPH.CENTER, 2)
para("本卷围绕项目的架构设计、关键功能实现与测试情况整理，作为开发文档的补充说明。", 10.5, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER, 12)

# ===== 一、项目问答 =====
heading("一、项目问答（10 组）", 1)

qa(1, "两个 App 怎么共享数据？为什么不直接读数据库文件？",
   ["进程隔离原则：直接读对方私有文件需要 sharedUserId 或 root，破坏 Android 沙箱模型。",
    "采用 signature 权限 + 只读 ContentProvider：主 App 控制投影字段与权限，看板只能读不能写。",
    "数据变更经 Room 失效回调 notifyChange(uri) 推送，看板 ContentObserver 秒级感知。"],
   "refrigerator_main/.../provider/IngredientContentProvider.kt；dashboard_module/.../IngredientProviderClient.kt")

qa(2, "为什么用 WorkManager 而不是 AlarmManager / 前台服务？",
   ["周期巡检需要 Doze 友好、设备重启后自动恢复、约束条件（充电/网络）声明式配置。",
    "CoroutineWorker 天然接入协程，可直接调用 Room 的 suspend API，无需手写线程切换。",
    "前台服务对『每日一次巡检』过重，且会常驻通知栏打扰用户。"],
   "refrigerator_main/.../work/ExpiryCheckWorker.kt、ExpiryReminderScheduler.kt")

qa(3, "保质期『临期』怎么算？为什么不用时间戳差？",
   ["统一本地日历日口径：到期日 = 入库日 + 保质期天数。",
    "剩余天数按日期差计算而非 24h 乘算，避免『今晚 23 点入库、明早算一天半』类误差。",
    "core ExpiryDates 单点实现，主 App 与看板语义完全一致。"],
   "core/.../domain/date/ExpiryDates.kt")

qa(4, "如何保证不内存泄漏？",
   ["viewModelScope 随页面销毁自动取消协程。",
    "StateFlow 用 stateIn(WhileSubscribed(5000))：无订阅即停止上游收集。",
    "ContentObserver 在 callbackFlow 的 awaitClose 中注销。",
    "数据库 @Volatile + 双检单例；全项目无 GlobalScope；Application 级 scope 仅做进程级装配并有注释。"],
   "dashboard_module/.../data/provider/IngredientProviderClient.kt；refrigerator_main/.../data/local/FridgeDatabase.kt")

qa(5, "三态 UI（加载/空/错误）怎么统一实现？",
   ["每个数据页 ViewModel 暴露 sealed UiState（Loading/Empty/Error/Content）。",
    "UI 层 when 穷举渲染，编译期保证不遗漏状态。",
    "错误文案全部 @StringRes 资源化，统一 StateLayouts 组件呈现。"],
   "refrigerator_main/.../ui/components/StateLayouts.kt")

qa(6, "Compose 里怎么用 MPAndroidChart 这种传统 View？",
   ["AndroidView 包裹传统 View，在 factory/update 块中配置。",
    "样式配置收敛到 core ChartStyles（色板/字号/线宽/饼图半径），避免 Compose 重组时重复配置。",
    "图表高度用尺寸资源 + coerceIn 限制，防横屏/小屏异常。"],
   "core/.../chart/ChartStyles.kt；dashboard_module/.../ui/charts/DashboardCharts.kt")

qa(7, "CSV 中文乱码怎么解决？",
   ["写 UTF-8 BOM 头（EF BB BF），Excel 据此识别编码。",
    "MediaStore 两阶段写入：IS_PENDING=1 写入、完成后置 0，保证半成品文件不可见。",
    "Android 10+ 走 MediaStore 免存储权限；legacy 版本 MediaScanner 扫描入库。"],
   "core/.../io/DownloadFiles.kt；dashboard_module/.../data/export/DashboardCsvExporter.kt")

qa(8, "signature 权限机制是什么？",
   ["主 App 在 Manifest 声明 permission 且 protectionLevel=signature；看板 uses-permission 申请。",
    "仅当两 APK 签名一致时系统自动授予，无需用户交互；否则 Provider 查询被拒。",
    "看板对查询被拒有专属错误态降级，不崩溃。"],
   "refrigerator_main/src/main/AndroidManifest.xml；dashboard_module/src/main/AndroidManifest.xml")

qa(9, "匹配算法复杂度与扩展性？",
   ["名称规范化 O(len)，之后集合交/差运算 O(n+m)。",
    "纯函数、零 Android 依赖，边界用例单元测试覆盖。",
    "升级语义匹配只需替换规范化函数（如同义词典/语义模型），分层结构不动。"],
   "refrigerator_main/.../domain/matching/RecipeMatcher.kt + 对应单测")

qa(10, "项目最大难点是什么？",
   ["跨进程数据通道的权限与刷新设计：signature 权限 + ContentObserver + 60s 进程缓存三层机制。",
    "降级矩阵的完整性：断网/权限拒绝/永久拒绝/无查看器/未装主 App/存储满/空数据，每条失败路径都有用户可见出口。",
    "其次是资源与错误文案的规范化重构（字符串/颜色/尺寸 token 化，ViewModel 零中文字面量）。"])

# ===== 二、关键代码说明 =====
heading("二、关键代码说明", 1)
items = [
    ("IngredientContentProvider", "query 只读投影、signature 校验入口、Room 失效 notifyChange 触发点；openFile 未开放，攻击面最小。"),
    ("IngredientProviderClient", "callbackFlow 注册 ContentObserver、awaitClose 注销、60s 进程缓存命中判断、runBlocking 仅出现在 Provider 内部且有注释说明原因。"),
    ("ExpiryDates（core）", "本地日历日口径：到期日派生、剩余天数日期差、临期窗口判定；两 App 共用。"),
    ("RecipeMatcher", "normalize → 品类键 → 集合覆盖分级 → 缺失清单；纯函数可单测。"),
    ("NetworkResult / BaseRemoteDataSource", "sealed 结果类 + 集中 IO 异常映射（超时/断网/HTTP 码 → 用户可读错误资源 id）。"),
    ("ExpiryCheckWorker + ExpiryReminderScheduler", "CoroutineWorker 巡检逻辑；DataStore 配置变化即 cancel+enqueue 重排周期任务。"),
    ("NotificationPermissions", "说明 → 请求 → 拒绝 → 永久拒绝（shouldShowRequestPermissionRationale 判定）→ 设置引导四段式。"),
    ("DashboardCsvExporter + DownloadFiles", "BOM 头、MediaStore IS_PENDING 两阶段、FileProvider 最小授权打开、错误分类（Permission/StorageFull/Write）。"),
    ("FridgeDatabase", "@Volatile + synchronized 双检单例；四表 Entity 与外键策略（type RESTRICT、recipe CASCADE）。"),
    ("FridgeApplication", "onCreate 仅做装配；applicationScope 为进程级 SupervisorJob，注释说明用途与边界。"),
]
for i, (name, desc) in enumerate(items, 1):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(3)
    r1 = p.add_run(f"{i}. {name}：")
    r1.font.bold = True
    r1.font.color.rgb = GREEN
    set_ea(r1)
    r2 = p.add_run(desc)
    set_ea(r2)

# ===== 三、已知问题与改进方向 =====
heading("三、已知问题与改进方向", 1)
issues = [
    ("在线菜谱来源为 HowToCook 开源中文菜谱库", "搜索在本地 68 道菜索引中完成，菜名与分类均为中文；详情通过 jsDelivr 拉取 Markdown，其中 12 道热门菜内置离线副本，其余菜谱需联网查看详情。菜谱 Markdown 中的图片暂未渲染为图片。"),
    ("匹配为名称规范化级，非语义级", "『番茄/西红柿』靠品类字典归一；跨词义同义词不识别，语义匹配列为展望。"),
    ("趋势窗口固定 7 天", "设计取舍：看板聚焦一周消耗规划；展望可配置区间。"),
    ("统计按库存条目数而非数量加总", "不同单位（个/克/升）不可直接相加；页面已注明统计口径。"),
    ("WorkManager 调度存在系统弹性", "巡检时刻不保证分钟级精确；Doze 友好、重启恢复，优于手写 AlarmManager。"),
    ("Release 未开启混淆", "当前包体 9.9MB/8.35MB，未开启 R8 与资源压缩，便于测试与排查问题；正式发布时会开启混淆并补充 proguard 规则。"),
    ("无云同步 / 多设备备份", "范围外，展望项。"),
    ("在线菜谱不加载菜品图片", "未引入图片库以控制范围；展望 Coil。"),
]
for t, d in issues:
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(3)
    r1 = p.add_run("· " + t + "：")
    r1.font.bold = True
    set_ea(r1)
    r2 = p.add_run(d)
    set_ea(r2)

# ===== 四、补充问答 =====
heading("四、补充问答（6 组）", 1)
qa(11, "为什么用 callbackFlow 而不是在 ViewModel 里直接 registerContentObserver？",
   ["callbackFlow 把『注册/注销』绑定到 Flow 的生命周期：收集开始注册、收集取消 awaitClose 注销，杜绝忘记注销。",
    "直接注册需要手动在 onCleared 注销，容易漏；且 Flow 可被 stateIn 共享与缓冲。"])
qa(12, "stateIn(WhileSubscribed(5000)) 的 5000ms 是干什么的？",
   ["配置切换/旋转屏时订阅会短暂消失，5 秒宽限避免上游（跨进程查询）反复重启；超过 5 秒无订阅才停止收集省资源。"])
qa(13, "MediaStore 的 IS_PENDING 解决什么问题？",
   ["写入期间文件对其他 App 不可见，避免查看器读到半文件；写完置 0 才发布，配合异常路径回滚删除。"])
qa(14, "到期日为什么不直接存数据库？",
   ["派生值落库会产生双写一致性问题（改保质期天数要同步改到期日）；stored_at + shelf_life_days 单一事实来源，到期日随时派生。"])
qa(15, "如果看板被别的 App 冒充读取怎么办？",
   ["signature 权限由系统按签名证书校验，第三方无法伪造；Provider 投影只暴露必要列，且只读。"])
qa(16, "在线菜谱的数据从哪里来？断网还能用吗？",
   ["菜谱索引来自 HowToCook 开源中文菜谱库（GitHub 十万 stars，Unlicense），App 内置 68 道菜的本地 JSON 索引，搜索在本地完成。",
    "详情优先读取内置的 12 道热门菜 Markdown；其余菜谱通过 jsDelivr CDN 拉取 GitHub 上的 Markdown 并解析为食材与步骤。",
    "断网时本地菜谱与 68 道菜索引的搜索仍可使用；非内置菜谱查看详情会提示网络错误并支持重试。"],
   "refrigerator_main/.../data/remote/recipe/ChineseRecipeIndex.kt、ChineseRecipeMarkdownParser.kt、DefaultOnlineRecipeRepository.kt")

para("", 8)
para("—— 问答卷完 ——", 9.5, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER)

doc.save(OUT)
print("saved:", OUT)

# 验证
chk = Document(OUT)
print("paragraphs:", len(chk.paragraphs))
heads = [p.text for p in chk.paragraphs if p.style.name.startswith("Heading")]
print("headings:", heads)
qcount = sum(1 for p in chk.paragraphs if p.text.startswith("Q") and "　" in p.text[:4])
print("qa blocks:", qcount)
