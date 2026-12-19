# -*- coding: utf-8 -*-
"""生成《冰箱管家》代码问答卷（.docx）——按课程要求统一简要回答三个问题。"""
import os
from docx import Document
from docx.shared import Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "冰箱管家_代码问答卷.docx")

GREEN = RGBColor(0x2F, 0x6B, 0x4F)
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


def heading(text):
    p = doc.add_paragraph(style="Heading 1")
    r = p.add_run(text)
    r.font.color.rgb = GREEN
    r.font.size = Pt(15)
    r.font.bold = True
    set_ea(r)
    return p


def point(text, indent=0.4):
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(indent)
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run("· " + text)
    r.font.size = Pt(10.5)
    set_ea(r)
    return p


def code_ref(text):
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.4)
    p.paragraph_format.space_after = Pt(8)
    r = p.add_run("相关代码：" + text)
    r.font.size = Pt(9.5)
    r.font.italic = True
    r.font.color.rgb = GRAY
    set_ea(r)
    return p


# ===== 标题区 =====
para("冰箱管家 —— 代码问答卷", 22, True, GREEN, WD_ALIGN_PARAGRAPH.CENTER, 4)
para("基于 Android 原生的食材管理与数据看板系统（主 App + 伴生看板双 APK）", 12, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER, 4)
para("姓名：谢坤　学号：202405100130　班级：物联网241　指导教师：邱景", 11, False, DARK, WD_ALIGN_PARAGRAPH.CENTER, 2)
para("按课程要求，对以下三个问题统一简要回答。", 10.5, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER, 12)

# ===== 一、数据是如何存储的？ =====
heading("1. 数据是如何存储的？")
para("主 App 的本地业务数据使用 Room（SQLite）持久化，数据库文件为 fridge.db，共 4 张表："
     "ingredient_types（食材品类：名称、分类、默认单位）、ingredients（库存：关联品类、入库时间、保质期天数、数量、单位）、"
     "recipes（菜谱：菜名、步骤）和 recipe_ingredients（菜谱所需食材：菜谱 ID、品类 ID、用量、单位）。"
     "库存通过 type_id 关联品类；菜谱所需食材通过 recipe_id / type_id 双外键关联，删除菜谱级联删除其食材关联，"
     "品类被引用时禁止删除。", space_after=4)
point("单一事实来源：到期日不落库，由 stored_at + shelf_life_days 实时派生，避免双写不一致。")
point("设置项（提醒天数、提醒时间、通知开关）保存在 Preferences DataStore，不写入数据库。")
point("在线菜谱：68 道候选菜名/分类/路径的索引作为 JSON 资产内置在 assets/chinese_recipes_index.json；"
      "12 道热门菜的 Markdown 详情内置在 assets/chinese_recipes/，其余菜谱每次查看时联网获取并解析，不在本地落库。")
point("跨 App 读取：看板不直接打开主 App 的私有数据库，而是通过 signature 权限保护的只读 ContentProvider"
      "（content://com.fridge.main.provider/ingredients）获取库存投影；主 App 在数据变更时 notifyChange，"
      "看板用 ContentObserver 自动刷新。")
code_ref("refrigerator_main/.../data/local/FridgeDatabase.kt、IngredientContentProvider.kt；dashboard_module/.../data/provider/IngredientProviderClient.kt")

# ===== 二、UI 是如何设计的？ =====
heading("2. UI 是如何设计的？")
para("采用原生 Android + Jetpack Compose（Material 3），按 MVVM 分层：Screen 只负责展示，ViewModel 暴露 StateFlow<UiState>，"
     "业务规则放在 domain 层，数据来自 Repository / Room；加载中、空数据、错误重试三种状态由统一的 StateLayouts 组件呈现。",
     space_after=4)
point("结构：主 App 底部三个标签页（食材库 / 菜谱库 / 在线搜索），另有设置、新增/编辑食材、食材详情、新增/编辑菜谱、菜谱详情、"
      "在线菜谱详情等页面；伴生看板是独立 App，首页为统计看板（概览卡、分类占比环形图、未来 7 天过期趋势折线图、食材明细），"
      "另有 CSV 导出页与导出结果弹窗。")
point("视觉规范：暖绿色系浅色主题，主色深绿、强调色橙色，颜色、尺寸、圆角集中定义在 core 的 colors.xml / dimens.xml 与 ChartStyles；"
      "所有用户可见文案放入 strings.xml（主 App + 看板 + core 共 347 条），不在代码中硬编码中文。")
point("图表：MPAndroidChart 通过 AndroidView 嵌入 Compose，样式统一封装在 core ChartStyles，图表高度按屏幕宽度在资源给定的上下限内自适应。")
point("交互与异常：表单输入逐项校验并给出错误提示；空态、加载失败、权限被拒、存储已满等失败路径均有提示、重试或返回入口。")
code_ref("refrigerator_main/.../ui/；dashboard_module/.../ui/；core/.../chart/ChartStyles.kt")

# ===== 三、本 APP 哪部分功能需要联网？ =====
heading("3. 本 APP 哪部分功能需要联网？")
para("只有“在线搜索”中查看非内置菜谱的详情需要联网，其余功能全部离线可用。", space_after=4)
point("搜索本身不联网：输入菜名后在本地 68 道中文菜谱索引中过滤，结果即时返回。")
point("查看详情需联网：点击非内置菜谱（约 56 道）时，通过 HTTPS 从 jsDelivr CDN 获取 GitHub 上 HowToCook 仓库对应的 Markdown，"
      "解析为所需食材（含量）与做法步骤后显示。")
point("断网兜底：12 道热门菜（红烧肉、宫保鸡丁、西红柿炒鸡蛋、水煮鱼、麻婆豆腐、糖醋排骨、酸辣土豆丝、蛋炒饭、可乐鸡翅、回锅肉、"
      "鱼香肉丝、清蒸鲈鱼）的详情已内置在安装包内，断网也能查看；其余菜谱断网时提示网络错误并支持重试。")
point("离线功能：食材库增删改查、菜谱录入与按库存匹配推荐、保质期计算、WorkManager 本地到期提醒、设置、看板统计与 CSV 导出均不需要联网。")
code_ref("refrigerator_main/.../data/remote/recipe/ChineseRecipeIndex.kt、ChineseRecipeMarkdownParser.kt、DefaultOnlineRecipeRepository.kt")

para("", 8)
para("—— 问答卷完 ——", 9.5, False, GRAY, WD_ALIGN_PARAGRAPH.CENTER)

doc.save(OUT)
print("saved:", OUT)

# 验证
chk = Document(OUT)
print("paragraphs:", len(chk.paragraphs))
print("headings:", [p.text for p in chk.paragraphs if p.style.name.startswith("Heading")])
