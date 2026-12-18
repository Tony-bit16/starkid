package com.fridge.main.data.repository

import android.content.Context
import com.fridge.core.network.BaseRemoteDataSource
import com.fridge.core.network.NetworkResult
import com.fridge.main.data.remote.recipe.ChineseRecipeIndex
import com.fridge.main.data.remote.recipe.ChineseRecipeMarkdownParser
import com.fridge.main.data.remote.recipe.OnlineRecipe
import com.fridge.main.data.remote.recipe.RecipeApi
import com.fridge.main.data.remote.recipe.toRecipeDraft
import kotlinx.coroutines.CancellationException

/**
 * 在线菜谱仓库实现。
 *
 * - 搜索：从本地 assets 索引过滤，无需网络；
 * - 详情：从 GitHub raw URL 获取 Markdown 并解析为结构化数据；
 * - 保存：复用本地 [RecipeRepository] 的校验与事务逻辑。
 */
class DefaultOnlineRecipeRepository(
    private val api: RecipeApi,
    private val recipeRepository: RecipeRepository,
    private val context: Context,
) : BaseRemoteDataSource(), OnlineRecipeRepository {

    override suspend fun searchRecipes(keyword: String): NetworkResult<List<OnlineRecipe>> {
        val query = keyword.trim()
        if (query.isEmpty()) return NetworkResult.Success(emptyList())

        // 本地索引搜索，不需要网络请求
        val entries = ChineseRecipeIndex.search(context, query)
        val recipes = entries.map { entry ->
            OnlineRecipe(
                id = entry.path,
                name = entry.name,
                category = entry.category,
                steps = emptyList(),
                ingredients = emptyList(),
            )
        }
        return NetworkResult.Success(recipes)
    }

    override suspend fun getRecipe(mealId: String): NetworkResult<OnlineRecipe?> {
        val path = mealId.trim()
        if (path.isEmpty()) {
            return NetworkResult.Failure("菜谱路径无效")
        }

        // 从索引中获取名称和分类
        val entry = ChineseRecipeIndex.findByPath(context, path)
        val name = entry?.name ?: path.substringAfterLast("/").removeSuffix(".md")
        val category = entry?.category ?: "未分类"

        // 先尝试读取随包内置的 Markdown（离线可用，答辩现场不怕断网）
        readBundledMarkdown(entry?.file)?.let { markdown ->
            return NetworkResult.Success(
                ChineseRecipeMarkdownParser.parse(
                    markdown = markdown,
                    path = path,
                    name = name,
                    category = category,
                ),
            )
        }

        // 内置副本不存在时才走网络，体现联网能力
        return execute(fallbackMessage = "加载菜谱失败，请稍后重试") {
            val markdown = api.getRecipeMarkdown(path)
            ChineseRecipeMarkdownParser.parse(
                markdown = markdown,
                path = path,
                name = name,
                category = category,
            )
        }
    }

    /**
     * 读取 assets 中随包内置的菜谱 Markdown。
     *
     * @param fileName 索引条目里的 ASCII 文件名（如 "r0001.md"）；为空表示未内置副本。
     * 读取失败（文件不存在等）返回 null，交由调用方回退到网络。
     */
    private fun readBundledMarkdown(fileName: String?): String? {
        if (fileName.isNullOrBlank()) return null
        return try {
            context.assets.open(BUNDLED_DIR + fileName).bufferedReader().use { it.readText() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (ignored: Throwable) {
            null
        }
    }

    override suspend fun saveToLocal(recipe: OnlineRecipe): Result<Long> = try {
        recipeRepository.saveRecipe(recipe.toRecipeDraft())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private companion object {
        /** 随包内置菜谱 Markdown 所在目录（assets 下）。 */
        const val BUNDLED_DIR = "chinese_recipes/"
    }
}
