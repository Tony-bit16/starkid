# -*- coding: utf-8 -*-
"""生成《冰箱管家》课程答辩 PPT（14 页：11 正页 + 3 备用页）。"""
import os
from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE
from pptx.oxml.ns import qn

BASE = os.path.dirname(os.path.abspath(__file__))          # D:\Fridge\delivery
ROOT = os.path.dirname(BASE)                                # D:\Fridge
SHOT = os.path.join(ROOT, "screenshots")
OUT = os.path.join(BASE, "冰箱管家_答辩PPT.pptx")

# 主题色（与 App 一致）
GREEN = RGBColor(0x2F, 0x6B, 0x4F)   # 墨绿
ORANGE = RGBColor(0xD9, 0x82, 0x2B)  # 橙
CREAM = RGBColor(0xFA, 0xF7, 0xF0)   # 米白底
DARK = RGBColor(0x33, 0x33, 0x33)
GRAY = RGBColor(0x66, 0x66, 0x66)
PANEL = RGBColor(0xEA, 0xF1, 0xEC)   # 浅绿面板
PANEL2 = RGBColor(0xFB, 0xF0, 0xE2)  # 浅橙面板
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
FONT = "微软雅黑"

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]

def set_run(r, text, size, bold=False, color=DARK, italic=False):
    r.text = text
    f = r.font
    f.size = Pt(size)
    f.bold = bold
    f.italic = italic
    f.color.rgb = color
    f.name = FONT
    rPr = r._r.get_or_add_rPr()
    ea = rPr.find(qn('a:ea'))
    if ea is None:
        ea = rPr.makeelement(qn('a:ea'), {})
        rPr.append(ea)
    ea.set('typeface', FONT)

def add_slide():
    s = prs.slides.add_slide(BLANK)
    bg = s.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, prs.slide_width, prs.slide_height)
    bg.fill.solid(); bg.fill.fore_color.rgb = CREAM
    bg.line.fill.background()
    bg.shadow.inherit = False
    return s

def box(s, l, t, w, h, fill=None, line=None, round_=True):
    shp = s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if round_ else MSO_SHAPE.RECTANGLE,
                             Inches(l), Inches(t), Inches(w), Inches(h))
    if round_:
        try: shp.adjustments[0] = 0.08
        except Exception: pass
    if fill is None:
        shp.fill.background()
    else:
        shp.fill.solid(); shp.fill.fore_color.rgb = fill
    if line is None:
        shp.line.fill.background()
    else:
        shp.line.color.rgb = line; shp.line.width = Pt(1)
    shp.shadow.inherit = False
    return shp

def text(s, l, t, w, h, lines, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, wrap=True):
    """lines: list of (text, size, bold, color) 或 list of list[(run,...)] 富文本段。"""
    tb = s.shapes.add_textbox(Inches(l), Inches(t), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = wrap
    tf.vertical_anchor = anchor
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    for i, ln in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        runs = ln if isinstance(ln, list) else [ln]
        for (txt, size, bold, color) in runs:
            set_run(p.add_run(), txt, size, bold, color)
    return tb

def bullets(s, l, t, w, h, items, size=15, gap=6, color=DARK, mark_color=ORANGE):
    tb = s.shapes.add_textbox(Inches(l), Inches(t), Inches(w), Inches(h))
    tf = tb.text_frame; tf.word_wrap = True
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    for i, it in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.space_after = Pt(gap)
        if isinstance(it, tuple):  # (加粗前缀, 正文)
            set_run(p.add_run(), "▪ ", size, True, mark_color)
            set_run(p.add_run(), it[0], size, True, GREEN)
            set_run(p.add_run(), it[1], size, False, color)
        else:
            set_run(p.add_run(), "▪ ", size, True, mark_color)
            set_run(p.add_run(), it, size, False, color)
    return tb

def header(s, title, sub=None, page=None):
    box(s, 0.55, 0.42, 0.09, 0.62, fill=ORANGE, round_=False)
    lines = [(title, 27, True, GREEN)]
    text(s, 0.82, 0.38, 10.6, 0.75, lines)
    if sub:
        text(s, 0.84, 1.02, 11.5, 0.4, [(sub, 13, False, GRAY)])
    if page:
        text(s, 11.6, 7.02, 1.5, 0.35, [(page, 11, False, GRAY)], align=PP_ALIGN.RIGHT)
    text(s, 0.55, 7.02, 6.0, 0.35, [("冰箱管家 · Android 原生双 App 课程答辩", 10, False, GRAY)])

def pic(s, name, l, t, h):
    path = os.path.join(SHOT, name)
    p = s.shapes.add_picture(path, Inches(l), Inches(t), height=Inches(h))
    p.line.color.rgb = RGBColor(0xDD, 0xDD, 0xDD); p.line.width = Pt(0.75)
    return p

def arrow(s, l, t, w, h, direction="right"):
    shp = s.shapes.add_shape(MSO_SHAPE.RIGHT_ARROW if direction == "right" else MSO_SHAPE.DOWN_ARROW,
                             Inches(l), Inches(t), Inches(w), Inches(h))
    shp.fill.solid(); shp.fill.fore_color.rgb = ORANGE
    shp.line.fill.background(); shp.shadow.inherit = False
    return shp

# ============ P1 封面 ============
s = add_slide()
box(s, 0, 0, 13.333, 2.1, fill=GREEN, round_=False)
text(s, 0.9, 0.5, 8.5, 1.0, [("冰箱管家", 44, True, WHITE)])
text(s, 0.92, 1.42, 9.0, 0.5, [("基于 Android 原生的食材管理与数据看板系统", 19, False, RGBColor(0xDD, 0xEA, 0xE2))])
text(s, 0.9, 2.6, 7.6, 2.2, [
    ("主 App《冰箱管家》 + 伴生看板《食材看板》", 17, True, GREEN),
    ("双 APK · 独立安装运行 · signature 权限跨进程关联", 14, False, DARK),
    ("", 8, False, DARK),
    ("一句话定位：管食材、推菜谱、提醒过期、看数据。", 14, False, ORANGE),
])
text(s, 0.9, 4.75, 7.0, 1.4, [
    ("答辩人：谢坤　学号：202405100130", 14, False, DARK),
    ("指导教师：邱景　班级：物联网241　日期：2026 年 12 月", 14, False, DARK),
])
pic(s, "shot_list.png", 8.9, 2.35, 4.6)
pic(s, "dashboard_cn.png", 11.0, 2.35, 4.6)

# ============ P2 项目概述 ============
s = add_slide()
header(s, "项目概述：为什么做、做成什么样", page="2 / 11")
pains = [
    ("过期浪费", "食材买了就忘，过期只能扔掉，\n家庭损耗大"),
    ("菜谱难选", "冰箱有货却不知道能做什么菜，\n反复点外卖"),
    ("库存无感", "没有统计、没有提醒、没有导出，\n库存是黑盒"),
]
x = 0.7
for t1, t2 in pains:
    box(s, x, 1.55, 3.85, 1.75, fill=PANEL2)
    text(s, x + 0.25, 1.75, 3.4, 0.45, [(t1, 17, True, ORANGE)])
    text(s, x + 0.25, 2.25, 3.45, 1.0, [(t2, 12.5, False, DARK)])
    x += 4.13
arrow(s, 6.35, 3.45, 0.65, 0.42, "down")
box(s, 0.7, 4.0, 11.95, 1.1, fill=PANEL)
text(s, 1.0, 4.18, 11.4, 0.8, [
    [("目标：", 15, True, GREEN), ("一套双 App 闭环 —— 主 App 管「买 · 存 · 做 · 提醒」，伴生看板管「统计 · 可视化 · 导出」。", 15, False, DARK)],
])
nums = [("2+1", "APK + 共享 core 模块"), ("8+3", "主 App / 看板界面数"), ("20+ 次", "Git 提交 · 全程留痕"), ("32 项", "JVM 单元测试全部通过")]
x = 0.7
for n, d in nums:
    box(s, x, 5.45, 2.87, 1.35, fill=WHITE, line=RGBColor(0xDD, 0xDD, 0xDD))
    text(s, x + 0.2, 5.62, 2.5, 0.55, [(n, 21, True, GREEN)])
    text(s, x + 0.2, 6.22, 2.55, 0.5, [(d, 11.5, False, GRAY)])
    x += 3.03

# ============ P3 技术栈与工程结构 ============
s = add_slide()
header(s, "技术栈与工程结构", sub="纯 Android 原生，跨平台框架零使用", page="3 / 11")
bullets(s, 0.7, 1.6, 5.9, 5.2, [
    ("语言 / UI：", "Kotlin + Jetpack Compose"),
    ("架构：", "MVVM — ViewModel + StateFlow + 协程"),
    ("持久化：", "Room（4 表）+ DataStore（设置）"),
    ("网络：", "Retrofit + OkHttp + Gson（jsDelivr Markdown / 本地 JSON 索引）"),
    ("后台任务：", "WorkManager 每日定时巡检提醒"),
    ("图表：", "MPAndroidChart（AndroidView 封装）"),
    ("环境：", "minSdk 24 · compileSdk 36 · JVM 17 · AGP 8.13"),
], size=14.5, gap=10)
# 模块图
box(s, 7.0, 1.7, 2.75, 1.5, fill=GREEN)
text(s, 7.15, 1.85, 2.5, 1.2, [(":refrigerator_main", 14, True, WHITE), ("主 App APK", 12, False, WHITE), ("食材/菜谱/在线/提醒/设置", 10.5, False, RGBColor(0xDD,0xEA,0xE2))])
box(s, 10.05, 1.7, 2.75, 1.5, fill=GREEN)
text(s, 10.2, 1.85, 2.5, 1.2, [(":dashboard_module", 14, True, WHITE), ("看板 APK", 12, False, WHITE), ("统计/图表/CSV 导出", 10.5, False, RGBColor(0xDD,0xEA,0xE2))])
arrow(s, 8.2, 3.35, 0.4, 0.55, "down")
arrow(s, 11.25, 3.35, 0.4, 0.55, "down")
box(s, 7.0, 4.0, 5.8, 1.6, fill=PANEL)
text(s, 7.2, 4.15, 5.45, 1.35, [
    (":core 共享库", 14.5, True, GREEN),
    ("主题 / 日期口径 / 权限 / 网络基类 / 图表样式 /", 12, False, DARK),
    ("文件工具 / 错误映射 / 格式化 —— 两 App 单一来源", 12, False, DARK),
])
box(s, 7.0, 5.85, 5.8, 0.95, fill=WHITE, line=RGBColor(0xDD,0xDD,0xDD))
text(s, 7.2, 6.0, 5.5, 0.7, [("数据不跨 App 复制，代码在 core 复用；两 App 可独立安装、独立验收。", 12, False, GRAY)])

# ============ P4 功能一 食材管理 ============
s = add_slide()
header(s, "核心功能一：食材全生命周期管理", page="4 / 11")
bullets(s, 0.7, 1.7, 7.9, 5.0, [
    ("录入：", "六字段表单（名称/分类/入库时间/保质期天数/数量/单位），行内实时校验 + 日期选择器"),
    ("列表：", "入库倒序 + 三色状态标签（新鲜 / 临期 / 已过期）+ 实时搜索过滤"),
    ("详情：", "自动推算到期日与剩余天数；支持编辑与删除（二次确认）"),
    ("三态：", "所有数据页具备 加载 / 空 / 错误 三态，错误可恢复"),
    ("持久化：", "Room 四表建模，品类字典 normalized_name 唯一索引作为匹配键"),
], size=15, gap=12)
pic(s, "shot_list.png", 8.85, 1.7, 4.6)
pic(s, "validation.png", 11.05, 1.7, 4.6)

# ============ P5 功能二 智能匹配 ============
s = add_slide()
header(s, "核心功能二：智能匹配推荐", sub="库存 × 菜谱 的集合运算，纯函数算法 + 单元测试", page="5 / 11")
bullets(s, 0.7, 1.75, 7.9, 5.0, [
    ("流程：", "库存品类集合 vs 菜谱所需食材集合 → 覆盖率分级"),
    ("输出：", "「完全能做」 / 「部分能做 + 缺失食材清单」"),
    ("详情：", "菜谱详情页高亮已有食材，缺什么一眼可见"),
    ("归一：", "名称规范化（trim / 小写 / 全半角 / 空白折叠）解决异名问题"),
    ("质量：", "RecipeMatcher 与 UI、数据库完全解耦，边界用例单测全绿"),
], size=15, gap=12)
pic(s, "recommend_cn.png", 8.85, 1.7, 4.6)
pic(s, "recipe_detail_cn.png", 11.05, 1.7, 4.6)

# ============ P6 功能三 在线菜谱与提醒 ============
s = add_slide()
header(s, "核心功能三：在线菜谱 与 保质期提醒", page="6 / 11")
bullets(s, 0.7, 1.7, 6.5, 5.2, [
    ("在线菜谱：", "HowToCook 中文菜谱库：本地 68 道索引搜索 / jsDelivr 详情 / 12 道内置离线兜底"),
    ("网络层：", "统一 NetworkResult 错误映射；断网降级弹窗 + 重试"),
    ("提醒：", "WorkManager 每日定时巡检（默认 09:00，可配置）"),
    ("通知：", "临期食材合并为一条通知，点击直达食材库"),
    ("设置：", "提醒天数 1~7、巡检时间、通知开关，DataStore 持久化，改后即重排任务"),
    ("权限：", "说明 → 请求 → 拒绝降级 → 永久拒绝引导系统设置，全程不崩溃"),
], size=14, gap=10)
pic(s, "fix_card3.png", 7.45, 1.7, 4.04)
pic(s, "notification_cn.png", 9.39, 1.7, 4.04)
pic(s, "settings_screen.png", 11.33, 1.7, 4.04)

# ============ P7 算法说明 ============
s = add_slide()
header(s, "算法说明：两个纯函数核心", sub="算法与 UI 解耦、可单测；两 App 共用同一口径", page="7 / 11")
box(s, 0.7, 1.7, 5.9, 4.5, fill=PANEL)
text(s, 1.0, 1.9, 5.3, 0.5, [("① 保质期口径 ExpiryDates（core）", 16, True, GREEN)])
bullets(s, 1.0, 2.5, 5.35, 3.6, [
    "到期日 = 入库日 + 保质期天数",
    "按「本地日历日」比较，而非 24h 乘算 —— 避免跨天 / 时区误差",
    "临期 = 到期前 N 天内（默认 3，设置可调 1~7）",
    "主 App 与看板在 core 单点实现，语义一致",
], size=13.5, gap=9)
box(s, 6.9, 1.7, 5.9, 4.5, fill=PANEL2)
text(s, 7.2, 1.9, 5.3, 0.5, [("② 匹配分级 RecipeMatcher", 16, True, ORANGE)])
bullets(s, 7.2, 2.5, 5.35, 3.6, [
    "normalize(name) → 品类唯一键（trim/小写/全半角/空白折叠）",
    "owned ⊇ required → 完全能做",
    "部分覆盖 → 部分能做，输出 required − owned 缺失清单",
    "复杂度 O(n+m)；纯函数、零 Android 依赖",
], size=13.5, gap=9, mark_color=GREEN)
box(s, 0.7, 6.4, 12.1, 0.62, fill=WHITE, line=RGBColor(0xDD,0xDD,0xDD))
text(s, 1.0, 6.52, 11.5, 0.4, [("扩展性：升级语义匹配只需替换规范化函数，分层结构不动。", 13, False, GRAY)])

# ============ P8 伴生：跨 App 数据通道 ============
s = add_slide()
header(s, "伴生模块：跨 App 只读数据通道", sub="不共享数据库文件、不用 sharedUserId —— 沙箱完整隔离", page="8 / 11")
bullets(s, 0.7, 1.7, 12.0, 2.4, [
    ("Provider：", "主 App 暴露 signature 权限只读 ContentProvider（authority：com.fridge.main.provider），投影字段最小化"),
    ("安全：", "仅两 APK 签名一致时系统自动授权；否则查询被拒 → 看板错误态降级，不崩溃"),
    ("刷新：", "ContentObserver 自动感知 + 60s 进程缓存抑制跨进程风暴 + 手动刷新显式加载态（三层机制）"),
    ("降级：", "未装主 App / 无数据 / 读取失败，均有专属友好页面"),
], size=14.5, gap=10)
# 时序图（横向流程）
y = 4.7
steps = [("看板 App\nViewModel", 0.7), ("ContentResolver\nquery()", 3.0), ("signature\n权限校验", 5.3), ("主 App Provider\n只读投影", 7.6), ("Room\n数据库", 9.9)]
for label, x in steps:
    box(s, x, y, 2.0, 1.05, fill=GREEN if x in (0.7, 9.9) else PANEL)
    c1 = WHITE if x in (0.7, 9.9) else GREEN
    c2 = RGBColor(0xDD,0xEA,0xE2) if x in (0.7, 9.9) else DARK
    parts = label.split("\n")
    text(s, x + 0.12, y + 0.16, 1.8, 0.8, [(parts[0], 12.5, True, c1), (parts[1], 11, False, c2)])
    if x < 9.9:
        arrow(s, x + 2.05, y + 0.38, 0.28, 0.28)
box(s, 3.0, 6.15, 8.6, 0.55, fill=PANEL2)
text(s, 3.25, 6.25, 8.2, 0.4, [("Room 失效 → notifyChange(uri) → 看板 Observer 秒级感知刷新", 12.5, True, ORANGE)])

# ============ P9 伴生：可视化与 CSV ============
s = add_slide()
header(s, "伴生模块：可视化 与 CSV 导出", page="9 / 11")
bullets(s, 0.7, 1.7, 6.6, 5.2, [
    ("指标卡：", "总数 / 临期 / 已过期 三卡，颜色语义与主 App 一致"),
    ("饼图：", "分类环形图，中心显示总计"),
    ("趋势：", "未来 7 天过期数量折线 + 数据点标注"),
    ("样式：", "core ChartStyles 统一配置，Compose 重组不重复设样式"),
    ("CSV：", "UTF-8 BOM 防 Excel 中文乱码"),
    ("存储：", "MediaStore 两阶段写入 Downloads/Fridge（Android 10+ 免存储权限）"),
    ("打开：", "FileProvider 最小授权查看器；无查看器降级提示"),
], size=13.5, gap=9)
pic(s, "dashboard_cn.png", 7.45, 1.7, 4.04)
pic(s, "dashboard_trend_cn.png", 9.39, 1.7, 4.04)
pic(s, "dash_export_cn.png", 11.33, 1.7, 4.04)

# ============ P10 成果与质量证据 ============
s = add_slide()
header(s, "成果展示与质量证据", page="10 / 11")
shots = ["shot_list.png", "recommend_cn.png", "dashboard_cn.png", "dash_export_cn.png"]
x = 0.7
for name in shots:
    pic(s, name, x, 1.7, 4.6)
    x += 2.15
bullets(s, 9.45, 1.8, 3.5, 5.0, [
    "Release 双包模拟器安装运行，crash buffer 为空",
    "三态 UI 与权限降级矩阵逐项截图验证",
    "单元测试（匹配 / 日期边界）全绿",
    "字符串 / 颜色 / 尺寸零硬编码，关键类 KDoc 注释完整",
    "README + docs 与代码逐轮同步（20+ 次 Git 提交）",
], size=12.5, gap=9)

# ============ P11 总结与展望 ============
s = add_slide()
header(s, "总结与展望", page="11 / 11")
box(s, 0.7, 1.65, 5.9, 4.3, fill=PANEL)
text(s, 1.0, 1.85, 5.3, 0.5, [("总结", 17, True, GREEN)])
bullets(s, 1.0, 2.4, 5.35, 3.4, [
    "完成需求全清单：双 App 闭环，7 条复杂度硬标准全过",
    "工程化收获：多模块分层（core 单一来源）",
    "降级式设计：每个失败路径都有用户可见出口",
    "协程生命周期纪律：无泄漏、无主线程阻塞",
    "文档与代码同步：20+ 次 Git 提交全程留痕",
], size=13, gap=8, mark_color=GREEN)
box(s, 6.9, 1.65, 5.9, 4.3, fill=PANEL2)
text(s, 7.2, 1.85, 5.3, 0.5, [("不足与展望", 17, True, ORANGE)])
bullets(s, 7.2, 2.4, 5.35, 3.4, [
    "匹配为名称级非语义级 → 同义词典 / 语义模型",
    "在线菜谱为纯文字 Markdown → 图片渲染 / 多源扩展",
    "趋势窗口固定 7 天 → 可配置区间",
    "可引入：Hilt 注入、Coil 图片、桌面 Widget、云同步",
], size=13, gap=8)
box(s, 0.7, 6.25, 12.1, 0.8, fill=GREEN)
text(s, 1.0, 6.42, 11.5, 0.5, [("谢谢观看 · 恳请各位老师批评指正（Q&A）", 17, True, WHITE)], align=PP_ALIGN.CENTER)

# ============ B1 数据库 E-R ============
s = add_slide()
header(s, "备用 B1：数据库四表 E-R", page="备用")
box(s, 0.7, 1.7, 3.7, 2.1, fill=PANEL)
text(s, 0.95, 1.85, 3.3, 1.9, [
    ("ingredient_types 品类字典", 13.5, True, GREEN),
    ("id · name", 11.5, False, DARK),
    ("normalized_name（唯一索引=匹配键）", 11.5, False, ORANGE),
    ("category · default_unit · created_at", 11.5, False, DARK),
])
box(s, 5.0, 1.7, 3.7, 2.3, fill=PANEL)
text(s, 5.25, 1.85, 3.3, 2.1, [
    ("ingredients 食材库存", 13.5, True, GREEN),
    ("id · type_id →FK RESTRICT", 11.5, False, DARK),
    ("name / category（下单时快照）", 11.5, False, DARK),
    ("stored_at · shelf_life_days", 11.5, False, DARK),
    ("quantity(Double) · unit", 11.5, False, DARK),
])
box(s, 9.3, 1.7, 3.5, 1.7, fill=PANEL2)
text(s, 9.55, 1.85, 3.1, 1.5, [
    ("recipes 菜谱", 13.5, True, ORANGE),
    ("id · name（索引）", 11.5, False, DARK),
    ("steps（换行分隔文本）", 11.5, False, DARK),
])
box(s, 9.3, 3.9, 3.5, 2.1, fill=PANEL2)
text(s, 9.55, 4.05, 3.1, 1.9, [
    ("recipe_ingredients 用料", 13.5, True, ORANGE),
    ("复合主键 recipe_id+type_id", 11.5, False, DARK),
    ("FK recipe CASCADE", 11.5, False, DARK),
    ("FK type RESTRICT", 11.5, False, DARK),
    ("quantity · unit", 11.5, False, DARK),
])
text(s, 4.45, 2.55, 0.6, 0.4, [("1:N", 12, True, GRAY)])
text(s, 8.75, 2.35, 0.6, 0.4, [("1:N", 12, True, GRAY)])
text(s, 8.75, 4.6, 0.6, 0.4, [("N:1", 12, True, GRAY)])
box(s, 0.7, 6.3, 12.1, 0.75, fill=WHITE, line=RGBColor(0xDD,0xDD,0xDD))
text(s, 1.0, 6.44, 11.6, 0.5, [("设计要点：到期日不落库，由 stored_at + shelf_life_days 派生；在线菜谱保存即写入本地表，无 source 列。", 12.5, False, GRAY)])

# ============ B2 降级矩阵 ============
s = add_slide()
header(s, "备用 B2：异常与降级总表", page="备用")
rows = [
    ("场景", "触发条件", "降级行为"),
    ("断网/接口受限", "HowToCook 详情请求失败", "提示弹窗 + 重试；12 道内置菜离线兜底"),
    ("通知权限拒绝", "用户拒绝授权", "提醒页横幅说明，其余功能正常"),
    ("通知永久拒绝", "拒绝且不再询问", "引导跳转系统设置"),
    ("未装主 App", "Provider 查询失败", "看板专属错误页 + 安装指引"),
    ("空数据", "食材库为空", "空态插画 + 操作引导"),
    ("无 CSV 查看器", "resolveActivity 为空", "提示已保存路径，不强行打开"),
    ("存储写入失败", "空间不足 / IO 异常", "导出失败分类提示（StorageFull/WriteFailed）"),
    ("签名不一致", "signature 权限未授予", "看板错误态降级，不崩溃"),
]
tbl = s.shapes.add_table(len(rows), 3, Inches(0.7), Inches(1.6), Inches(12.0), Inches(5.2)).table
tbl.columns[0].width = Inches(2.6); tbl.columns[1].width = Inches(4.0); tbl.columns[2].width = Inches(5.4)
for ri, row in enumerate(rows):
    for ci, val in enumerate(row):
        cell = tbl.cell(ri, ci)
        cell.fill.solid()
        cell.fill.fore_color.rgb = GREEN if ri == 0 else (WHITE if ri % 2 else PANEL)
        cell.margin_left = Inches(0.12); cell.margin_right = Inches(0.08)
        cell.margin_top = Inches(0.04); cell.margin_bottom = Inches(0.04)
        cell.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = cell.text_frame.paragraphs[0]
        set_run(p.add_run(), val, 12.5 if ri else 13.5, ri == 0, WHITE if ri == 0 else DARK)

# ============ B3 典型问题 ============
s = add_slide()
header(s, "备用 B3：典型问题记录（踩坑与解决）", page="备用")
rows = [
    ("问题", "根因", "解决"),
    ("git push 报 Permission denied (publickey)", "中文用户名 HOME 被 Git ssh 按 GBK 解析乱码，读不到私钥", "密钥副本放 D:\\ssh-home，push 前设 HOME 环境变量"),
    ("Kotlin 源码中文写坏，K2 编译崩溃", "PowerShell Set-Content 以默认编码重写 UTF-8 文件", "一律用文件级编辑工具改源码，改后即编译验证"),
    ("Compose 枚举资源标注不生效", "@StringRes 标在属性上未作用于 getter", "改为 @get:StringRes"),
    ("adb screencap 管道保存失败", "PS 5.1 Set-Content -Encoding Byte 类型不匹配", "screencap 先写 /sdcard 再 adb pull"),
]
tbl = s.shapes.add_table(len(rows), 3, Inches(0.7), Inches(1.7), Inches(12.0), Inches(4.4)).table
tbl.columns[0].width = Inches(4.2); tbl.columns[1].width = Inches(4.2); tbl.columns[2].width = Inches(3.6)
for ri, row in enumerate(rows):
    for ci, val in enumerate(row):
        cell = tbl.cell(ri, ci)
        cell.fill.solid()
        cell.fill.fore_color.rgb = GREEN if ri == 0 else (WHITE if ri % 2 else PANEL)
        cell.margin_left = Inches(0.12); cell.margin_right = Inches(0.08)
        cell.margin_top = Inches(0.06); cell.margin_bottom = Inches(0.06)
        cell.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = cell.text_frame.paragraphs[0]
        set_run(p.add_run(), val, 12 if ri else 13, ri == 0, WHITE if ri == 0 else DARK)

prs.save(OUT)
print("saved:", OUT)

# ============ 验证 ============
chk = Presentation(OUT)
print("slides:", len(chk.slides))
for i, sl in enumerate(chk.slides, 1):
    pics = sum(1 for sh in sl.shapes if sh.shape_type == 13)
    print(f"  slide {i}: shapes={len(sl.shapes)} pictures={pics}")
