package com.fridge.main.ui.screens.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.domain.matching.RecipeMatchResult
import com.fridge.main.ui.common.ScreenStateContent
import com.fridge.main.ui.components.RefreshableContent
import com.fridge.main.ui.model.RecipeUiModel

/**
 * 菜谱列表页。
 *
 * 顶部提供“全部菜谱 / 推荐菜谱”筛选；推荐结果由 [RecipeListViewModel] 在后台
 * 使用 [com.fridge.main.domain.matching.RecipeMatcher] 计算，页面只负责展示等级与缺失食材。
 */
@Composable
fun RecipeListScreen(
    uiState: RecipeListUiState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onFilterChange: (RecipeListFilter) -> Unit,
    onRetry: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onGoOnline: () -> Unit,
    onAddIngredient: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emptyTitle = when {
        uiState.filter == RecipeListFilter.ALL -> stringResource(R.string.recipe_list_empty_all_title)
        uiState.emptyReason == RecipeListEmptyReason.NO_INGREDIENTS ->
            stringResource(R.string.recipe_list_empty_no_ingredients_title)
        uiState.emptyReason == RecipeListEmptyReason.NO_RECIPES ->
            stringResource(R.string.recipe_list_empty_no_recipes_title)
        else -> stringResource(R.string.recipe_list_empty_recommended_title)
    }
    val emptyMessage = when {
        uiState.filter == RecipeListFilter.ALL -> stringResource(R.string.recipe_list_empty_all_message)
        uiState.emptyReason == RecipeListEmptyReason.NO_INGREDIENTS ->
            stringResource(R.string.recipe_list_empty_no_ingredients_message)
        uiState.emptyReason == RecipeListEmptyReason.NO_RECIPES ->
            stringResource(R.string.recipe_list_empty_no_recipes_message)
        else -> stringResource(R.string.recipe_list_empty_recommended_message)
    }
    val emptyActionLabel = when {
        uiState.filter == RecipeListFilter.RECOMMENDED &&
            uiState.emptyReason == RecipeListEmptyReason.NO_INGREDIENTS ->
            stringResource(R.string.recipe_list_empty_no_ingredients_action)
        uiState.filter == RecipeListFilter.RECOMMENDED &&
            uiState.emptyReason == RecipeListEmptyReason.NO_RECIPES ->
            stringResource(R.string.recipe_list_empty_no_recipes_action)
        else -> null
    }
    val onEmptyAction: (() -> Unit)? = when {
        uiState.filter == RecipeListFilter.RECOMMENDED &&
            uiState.emptyReason == RecipeListEmptyReason.NO_INGREDIENTS -> onAddIngredient
        uiState.filter == RecipeListFilter.RECOMMENDED &&
            uiState.emptyReason == RecipeListEmptyReason.NO_RECIPES -> onGoOnline
        else -> null
    }

    Column(modifier = modifier.fillMaxSize()) {
        RecipeFilterRow(
            selected = uiState.filter,
            onSelected = onFilterChange,
        )

        ScreenStateContent(
            state = uiState.content,
            onRetry = onRetry,
            emptyTitle = emptyTitle,
            emptyMessage = emptyMessage,
            emptyActionLabel = emptyActionLabel,
            onEmptyAction = onEmptyAction,
            modifier = Modifier.weight(1f),
        ) { items ->
            RefreshableContent(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = dimensionResource(CoreR.dimen.fridge_screen_padding),
                        end = dimensionResource(CoreR.dimen.fridge_screen_padding),
                        bottom = dimensionResource(CoreR.dimen.fridge_screen_padding),
                    ),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
                ) {
                    item {
                        Text(
                            text = if (uiState.filter == RecipeListFilter.ALL) {
                                stringResource(R.string.recipe_list_count_all, items.size)
                            } else {
                                stringResource(R.string.recipe_list_count_recommended, items.size)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(items = items, key = { it.recipe.id }) { item ->
                        RecipeCard(
                            item = item,
                            onClick = { onRecipeClick(item.recipe.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeFilterRow(
    selected: RecipeListFilter,
    onSelected: (RecipeListFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_screen_padding),
                vertical = dimensionResource(CoreR.dimen.fridge_space_8),
            ),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_8)),
    ) {
        RecipeListFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = { Text(stringResource(filter.labelRes)) },
            )
        }
    }
}

@Composable
private fun RecipeCard(
    item: RecipeListItem,
    onClick: () -> Unit,
) {
    val recipe = item.recipe
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = dimensionResource(CoreR.dimen.fridge_card_elevation),
        ),
    ) {
        Row(
            modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_16)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 菜名首字作为占位图标，避免为每道菜引入图片资源。
            Surface(
                modifier = Modifier.size(dimensionResource(R.dimen.main_avatar_size)),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = recipe.name.take(1),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_12)))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.match != null) {
                    MatchSummary(
                        match = item.match,
                        modifier = Modifier.padding(
                            top = dimensionResource(CoreR.dimen.fridge_shape_extra_small),
                        ),
                    )
                } else {
                    val noneLabel = stringResource(R.string.recipe_ingredients_none)
                    Text(
                        text = stringResource(
                            R.string.recipe_list_needed_summary,
                            recipe.ingredientSummary.ifEmpty { noneLabel },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            top = dimensionResource(CoreR.dimen.fridge_shape_extra_small),
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_12)))

            Text(
                text = stringResource(R.string.recipe_list_step_count, recipe.stepCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun MatchSummary(
    match: RecipeMatchResult,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecipeMatchBadge(level = match.level)
            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_8)))
            Text(
                text = stringResource(
                    R.string.recipe_list_match_ready,
                    match.availableCount,
                    match.totalCount,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (match.totalCount == 0) {
            Text(
                text = stringResource(R.string.recipe_list_match_no_list),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
        } else if (match.missingIngredients.isEmpty()) {
            Text(
                text = stringResource(R.string.recipe_list_match_ready_full),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
        } else {
            Text(
                text = stringResource(
                    R.string.recipe_list_match_missing,
                    match.missingIngredients.joinToString("、"),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
        }
    }
}
