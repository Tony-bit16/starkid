package com.fridge.main.data.remote.recipe

import retrofit2.http.GET
import retrofit2.http.Path

/**
 * HowToCook GitHub 仓库菜谱接口。
 *
 * 通过 GitHub raw URL 获取 Markdown 格式的中文菜谱内容。
 * 搜索功能改为本地索引过滤，此接口仅用于获取详情。
 */
interface RecipeApi {

    /**
     * 获取指定路径的 Markdown 菜谱原文。
     *
     * @param path 相对于仓库根目录的路径，如 `dishes/vegetable_dish/西红柿炒鸡蛋.md`
     */
    @GET("{path}")
    suspend fun getRecipeMarkdown(@Path("path", encoded = true) path: String): String
}
