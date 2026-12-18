package com.fridge.main.domain.online

import java.util.Locale

/**
 * 在线菜谱（TheMealDB）中文关键词翻译器。
 *
 * TheMealDB 是英文菜谱库，`search.php` 按英文菜名子串匹配，中文关键词原样发出
 * 永远搜不到结果。本工具在发请求前把常见中文食材/菜品词映射为英文检索词：
 * - 命中多个词典项时按“最长匹配优先”，例如“番茄炒蛋”优先命中整菜名；
 * - 查询本身是英文时原样返回，不改变原有英文搜索行为；
 * - 纯字母数字等无法识别的查询返回 null，由界面提示改用热门关键词或英文。
 *
 * 该映射是纯函数、无 Android 依赖，便于 JVM 单元测试。
 */
object OnlineKeywordTranslator {

    /** 中文关键词 -> TheMealDB 菜名检索词。键一般覆盖同义词，按最长键优先匹配。 */
    private val TERMS: Map<String, String> = mapOf(
        // 常见菜名（长度优先，命中后不再回退到短词）
        "番茄炒蛋" to "egg",
        "西红柿炒蛋" to "egg",
        "宫保鸡丁" to "chicken",
        "辣子鸡" to "chicken",
        "红烧肉" to "pork",
        "回锅肉" to "pork",
        "糖醋排骨" to "pork",
        "鱼香肉丝" to "pork",
        "麻婆豆腐" to "tofu",
        "牛肉面" to "beef",
        "酸辣汤" to "soup",
        "蛋炒饭" to "fried rice",
        "炒饭" to "fried rice",
        "烤鸭" to "duck",
        "烤鸡" to "chicken",
        // 肉类与水产
        "鸡肉" to "chicken",
        "鸡胸" to "chicken",
        "鸡腿" to "chicken",
        "鸡翅" to "chicken",
        "鸡汤" to "chicken",
        "鸡" to "chicken",
        "牛肉" to "beef",
        "牛" to "beef",
        "猪肉" to "pork",
        "五花肉" to "pork",
        "排骨" to "pork",
        "猪" to "pork",
        "培根" to "bacon",
        "火腿" to "ham",
        "香肠" to "sausage",
        "羊肉" to "lamb",
        "羊" to "lamb",
        "鱼肉" to "fish",
        "三文鱼" to "salmon",
        "金枪鱼" to "tuna",
        "鱼" to "fish",
        "虾仁" to "shrimp",
        "大虾" to "shrimp",
        "虾" to "shrimp",
        "螃蟹" to "crab",
        "蟹" to "crab",
        "海鲜" to "fish",
        "鸭" to "duck",
        // 蛋奶与主食
        "鸡蛋" to "egg",
        "蛋" to "egg",
        "奶酪" to "cheese",
        "芝士" to "cheese",
        "牛奶" to "milk",
        "酸奶" to "yogurt",
        "黄油" to "butter",
        "米饭" to "rice",
        "饭" to "rice",
        "意大利面" to "pasta",
        "意面" to "pasta",
        "面条" to "noodle",
        "面" to "noodle",
        "面包" to "bread",
        "饺子" to "dumpling",
        // 蔬菜
        "土豆" to "potato",
        "马铃薯" to "potato",
        "番茄" to "tomato",
        "西红柿" to "tomato",
        "洋葱" to "onion",
        "大蒜" to "garlic",
        "蒜" to "garlic",
        "蘑菇" to "mushroom",
        "茄子" to "aubergine",
        "青椒" to "pepper",
        "辣椒" to "pepper",
        "胡萝卜" to "carrot",
        "黄瓜" to "cucumber",
        "南瓜" to "pumpkin",
        "玉米" to "corn",
        "菠菜" to "spinach",
        "西兰花" to "broccoli",
        "生菜" to "lettuce",
        "豆腐" to "tofu",
        // 点心与甜品
        "甜点" to "cake",
        "甜品" to "cake",
        "蛋糕" to "cake",
        "煎饼" to "pancake",
        "薄饼" to "pancake",
        "馅饼" to "pie",
        "派" to "pie",
        "布丁" to "pudding",
        "巧克力" to "chocolate",
        "香蕉" to "banana",
        "苹果" to "apple",
        "柠檬" to "lemon",
        "草莓" to "strawberry",
        "汉堡" to "burger",
        "三明治" to "sandwich",
        "沙拉" to "salad",
        // 品类关键词
        "咖喱" to "curry",
        "汤" to "soup",
        "牛排" to "steak",
        "卷饼" to "wrap",
    )

    /** 按“最长键优先”排序后的词典，避免每轮查询重新排序。 */
    private val ORDERED_TERMS: List<Pair<String, String>> =
        TERMS.entries.sortedByDescending { it.key.length }.map { it.key to it.value }

    /** 查询中是否包含汉字（用于区分中文检索与英文菜名检索）。 */
    fun hasChinese(text: String): Boolean =
        text.any { ch -> Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN }

    /**
     * 把中文查询翻译为 TheMealDB 检索词。
     *
     * @return 英文检索词；查询不含中文或未命中词典时返回 null。
     */
    fun translate(query: String): String? {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !hasChinese(trimmed)) return null
        val normalized = trimmed.lowercase(Locale.ROOT)
        return ORDERED_TERMS.firstOrNull { normalized.contains(it.first) }?.second
    }
}
