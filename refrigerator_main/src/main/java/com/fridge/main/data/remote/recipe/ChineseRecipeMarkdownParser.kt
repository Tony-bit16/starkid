package com.fridge.main.data.remote.recipe

/**
 * HowToCook Markdown 菜谱解析器。
 *
 * 将 GitHub 上的中文 Markdown 菜谱解析为 [OnlineRecipe] 领域模型。
 * 支持两种常见格式：
 * - `## 必备原料和工具` 下的 `- 食材名 用量` 列表
 * - `## 步骤` 下的有序/无序步骤列表
 */
internal object ChineseRecipeMarkdownParser {

    private val INGREDIENT_LINE_REGEX = Regex("""^[-*]\s+(.+)$""")
    private val STEP_NUMBERED_REGEX = Regex("""^\d+[.、)\]]\s*(.+)$""")
    private val STEP_BULLET_REGEX = Regex("""^[-*]\s+(.+)$""")

    /**
     * 解析 Markdown 内容为 [OnlineRecipe]。
     *
     * @param markdown 原始 Markdown 文本
     * @param path GitHub 路径，用作唯一 id
     * @param name 菜谱名称（从索引中获取）
     * @param category 分类（从索引中获取）
     */
    fun parse(
        markdown: String,
        path: String,
        name: String,
        category: String,
    ): OnlineRecipe {
        val sections = parseSections(markdown)
        val ingredients = parseIngredients(sections)
        val steps = parseSteps(sections)

        return OnlineRecipe(
            id = path,
            name = name.trim(),
            category = category.ifBlank { "未分类" },
            steps = steps,
            ingredients = ingredients,
        )
    }

    /**
     * 按 `##` 标题拆分 Markdown 为段落映射。
     * key 为小写标题，value 为该标题下的内容行。
     */
    private fun parseSections(markdown: String): Map<String, List<String>> {
        val sections = mutableMapOf<String, MutableList<String>>()
        var currentSection = ""
        val lines = markdown.lines()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("## ")) {
                currentSection = trimmed.removePrefix("## ").trim().lowercase()
                sections.getOrPut(currentSection) { mutableListOf() }
            } else if (currentSection.isNotEmpty()) {
                sections[currentSection]?.add(line)
            }
        }
        return sections
    }

    /**
     * 从「必备原料和工具」「原料」「食材」「材料」等段落提取食材列表。
     *
     * HowToCook 的「必备原料和工具」只有食材名、没有用量，用量写在「计算」段落里，
     * 因此这里会把「计算」中同名的用量回填到食材上；没有对应用量时回退为「适量」。
     */
    private fun parseIngredients(sections: Map<String, List<String>>): List<OnlineIngredient> {
        val ingredientKeys = listOf("必备原料和工具", "原料", "食材", "材料", "配料", "主料", "辅料")
        val lines = ingredientKeys.firstNotNullOfOrNull { key ->
            sections.entries.find { it.key.contains(key) }?.value
        } ?: return emptyList()

        // 「计算」段落：以食材名开头、后面跟用量，用于回填
        val measureByIngredient = sections.entries
            .firstOrNull { it.key.contains("计算") }
            ?.value
            ?.mapNotNull { line ->
                val trimmed = line.trim()
                if (!trimmed.startsWith("-") && !trimmed.startsWith("*")) return@mapNotNull null
                val content = INGREDIENT_LINE_REGEX.matchEntire(trimmed)?.groupValues?.get(1)?.trim()
                    ?: return@mapNotNull null
                val (itemName, itemMeasure) = splitIngredient(content)
                if (itemName.isEmpty() || itemMeasure.isEmpty()) null else itemName to itemMeasure
            }
            .orEmpty()
            .toMap()

        return lines.mapNotNull { line ->
            val trimmed = line.trim()
            val match = INGREDIENT_LINE_REGEX.matchEntire(trimmed) ?: return@mapNotNull null
            val content = match.groupValues[1].trim()
            if (content.isEmpty()) return@mapNotNull null

            val (rawName, inlineMeasure) = splitIngredient(content)
            val name = rawName.trim()
            if (name.isEmpty()) return@mapNotNull null

            // 「计算」段落里的用量优先（更准确），其次才是清单行里自带的用量
            val measure = measureByIngredient[name].orEmpty().ifEmpty { inlineMeasure }
            val (quantity, unit) = parseMeasure(measure)
            OnlineIngredient(
                name = name.take(MAX_INGREDIENT_NAME_LENGTH).trim(),
                measure = measure.ifEmpty { "适量" },
                quantity = quantity,
                unit = unit,
            )
        }.take(MAX_INGREDIENT_COUNT)
    }

    /**
     * 将 "西红柿 2个" 或 "盐 适量" 拆分为名称和用量。
     */
    private fun splitIngredient(raw: String): Pair<String, String> {
        // 尝试按空格、制表符、中文空格拆分
        val parts = raw.split(Regex("""[\s\t ]+"""), limit = 2)
        if (parts.size >= 2) {
            return parts[0].trim() to parts[1].trim()
        }
        // 没有明确分隔时，整个作为名称
        return raw.trim() to ""
    }

    /**
     * 从「步骤」「做法」「操作」「制作方法」等段落提取步骤列表。
     */
    private fun parseSteps(sections: Map<String, List<String>>): List<String> {
        // HowToCook 用「操作」作为步骤段落标题，其余关键字兼容其他书写习惯
        val stepKeys = listOf("操作", "步骤", "做法", "制作方法", "制作步骤", "烹饪步骤")
        val lines = stepKeys.firstNotNullOfOrNull { key ->
            sections.entries.find { it.key.contains(key) }?.value
        } ?: return emptyList()

        return lines.mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null

            // 子标题（### 五花肉一段处理）保留为分组标记，便于阅读时区分阶段
            if (trimmed.startsWith("#")) {
                return@mapNotNull trimmed.trimStart('#').trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let { "【$it】" }
            }

            // 优先匹配编号步骤 "1. xxx" 或 "1、xxx"
            val numberedMatch = STEP_NUMBERED_REGEX.matchEntire(trimmed)
            if (numberedMatch != null) {
                return@mapNotNull numberedMatch.groupValues[1].trim().takeIf { it.isNotEmpty() }
            }

            // 再匹配无序列表 "- xxx"
            val bulletMatch = STEP_BULLET_REGEX.matchEntire(trimmed)
            if (bulletMatch != null) {
                return@mapNotNull bulletMatch.groupValues[1].trim().takeIf { it.isNotEmpty() }
            }

            // 普通非空行也作为步骤；跳过图片与纯提示性文字
            trimmed.takeIf { it.isNotEmpty() && !it.startsWith("!") && !MARKDOWN_IMAGE_REGEX.containsMatchIn(trimmed) }
        }.take(MAX_STEP_COUNT)
    }

    /**
     * 把中文用量文本解析为数量与单位。
     * 例如 "2个" → (2.0, "个"), "适量" → (1.0, "适量"), "500g" → (500.0, "g")
     */
    private fun parseMeasure(raw: String): Pair<Double, String> {
        val value = raw.trim()
        if (value.isEmpty()) return 1.0 to "适量"

        // "适量" / "少许" / "若干" 等模糊量词
        if (AMBIGUOUS_QUANTITIES.any { value.contains(it) }) {
            return 1.0 to "适量"
        }

        // 数字 + 单位：如 "500g", "2个", "1.5升", "30ml"
        CHINESE_MEASURE_REGEX.matchEntire(value)?.let { match ->
            val quantity = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (quantity != null && quantity > 0) {
                val unit = match.groupValues[2].trim().take(MAX_UNIT_LENGTH)
                return quantity to unit.ifEmpty { "适量" }
            }
        }

        // 纯数字
        val pureNumber = value.toDoubleOrNull()
        if (pureNumber != null && pureNumber > 0) {
            return pureNumber to "适量"
        }

        // 分数形式 "1/2杯"
        FRACTION_CN_REGEX.matchEntire(value)?.let { match ->
            val numerator = match.groupValues[1].toDoubleOrNull() ?: 0.0
            val denominator = match.groupValues[2].toDoubleOrNull() ?: 0.0
            if (denominator > 0) {
                val unit = match.groupValues[3].trim().take(MAX_UNIT_LENGTH)
                return (numerator / denominator) to unit.ifEmpty { "适量" }
            }
        }

        return 1.0 to "适量"
    }

    private val CHINESE_MEASURE_REGEX = Regex("""^(\d+(?:[.,]\d+)?)\s*(.*)$""")
    private val FRACTION_CN_REGEX = Regex("""^(\d+)\s*/\s*(\d+)\s*(.*)$""")

    /** Markdown 图片语法 `![alt](path)`，HowToCook 菜谱里大量存在，不应作为步骤展示。 */
    private val MARKDOWN_IMAGE_REGEX = Regex("""!\[[^\]]*]\([^)]*\)""")

    private val AMBIGUOUS_QUANTITIES = listOf("适量", "少许", "若干", "一点点", "按需", "随意")

    private const val MAX_INGREDIENT_COUNT = 30
    private const val MAX_INGREDIENT_NAME_LENGTH = 30
    private const val MAX_UNIT_LENGTH = 10
    private const val MAX_STEP_COUNT = 30
}
