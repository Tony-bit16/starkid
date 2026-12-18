package com.fridge.main.data.repository

import com.fridge.core.network.NetworkResult
import com.fridge.main.data.remote.recipe.OnlineRecipe

/**
 * 在线菜谱仓库。
 *
 * 搜索从本地索引过滤（无需网络），详情从 GitHub 获取 Markdown 并解析；
 * UI 不直接依赖 Retrofit 或 Room。
 */
interface OnlineRecipeRepository {

    /** 按菜名搜索；从本地索引过滤，空关键词返回空列表。 */
    suspend fun searchRecipes(keyword: String): NetworkResult<List<OnlineRecipe>>

    /** 按 GitHub 路径获取详情；不存在时返回 Failure。 */
    suspend fun getRecipe(mealId: String): NetworkResult<OnlineRecipe?>

    /** 把在线菜谱写入本地 Room；成功返回本地自增 id。 */
    suspend fun saveToLocal(recipe: OnlineRecipe): Result<Long>
}
