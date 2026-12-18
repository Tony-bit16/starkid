package com.fridge.main.data.remote.recipe

/**
 * 在线菜谱的领域模型。
 *
 * 数据来源为 HowToCook GitHub 仓库的中文 Markdown 菜谱。
 * [id] 使用 GitHub 路径作为唯一标识；
 * [category] 为中文分类（蔬菜类、肉类等）；
 * [ingredients] 和 [steps] 均为中文内容。
 */
data class OnlineRecipe(
    val id: String,
    val name: String,
    val category: String,
    val steps: List<String>,
    val ingredients: List<OnlineIngredient>,
)

/** 在线菜谱的一项食材。 */
data class OnlineIngredient(
    val name: String,
    val measure: String,
    val quantity: Double,
    val unit: String,
)
