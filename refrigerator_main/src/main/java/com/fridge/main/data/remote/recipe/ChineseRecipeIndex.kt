package com.fridge.main.data.remote.recipe

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 本地中文菜谱索引条目。
 *
 * [file] 是随包内置 Markdown 的 assets 文件名（纯 ASCII 编号，如 "r0001.md"）。
 * 用 ASCII 编号而不是中文原名，是因为 aapt2 打包 assets 时会按平台编码转码
 * 中文文件名，导致运行时按 UTF-8 拼出的名字对不上；空串表示未内置副本。
 */
data class ChineseRecipeEntry(
    val name: String,
    val category: String,
    val path: String,
    val file: String = "",
)

/**
 * 从 assets 加载的中文菜谱索引，用于本地关键词搜索。
 *
 * 搜索不依赖网络：按菜名子串匹配，即时返回结果。
 * 详情内容仍从 GitHub raw URL 获取。
 */
internal object ChineseRecipeIndex {

    private const val INDEX_ASSET = "chinese_recipes_index.json"

    @Volatile
    private var cachedEntries: List<ChineseRecipeEntry>? = null

    /**
     * 加载索引（首次调用时从 assets 读取并缓存）。
     */
    fun load(context: Context): List<ChineseRecipeEntry> {
        cachedEntries?.let { return it }
        synchronized(this) {
            cachedEntries?.let { return it }
            val json = context.assets.open(INDEX_ASSET).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<ChineseRecipeEntry>>() {}.type
            val entries: List<ChineseRecipeEntry> = Gson().fromJson(json, type)
            cachedEntries = entries
            return entries
        }
    }

    /**
     * 按关键词搜索菜谱名称（子串匹配，不区分大小写）。
     *
     * @return 匹配的菜谱列表；空关键词返回空列表。
     */
    fun search(context: Context, keyword: String): List<ChineseRecipeEntry> {
        val query = keyword.trim()
        if (query.isEmpty()) return emptyList()
        val entries = load(context)
        return entries.filter { it.name.contains(query, ignoreCase = true) }
    }

    /**
     * 根据路径查找单个菜谱条目。
     */
    fun findByPath(context: Context, path: String): ChineseRecipeEntry? {
        val entries = load(context)
        return entries.find { it.path == path }
    }
}
