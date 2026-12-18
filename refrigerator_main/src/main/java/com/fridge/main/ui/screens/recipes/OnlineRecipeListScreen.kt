package com.fridge.main.ui.screens.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.data.remote.recipe.OnlineRecipe
import com.fridge.main.ui.components.EmptyStateLayout
import com.fridge.main.ui.components.ErrorStateLayout
import com.fridge.main.ui.components.LoadingStateLayout
import com.fridge.main.ui.components.RefreshableContent
import kotlinx.coroutines.delay

/**
 * 在线菜谱搜索页。
 *
 * 搜索框始终可见；结果区域按 Idle/Loading/Empty/Error/Success 独立渲染，
 * 网络失败除错误页外还会弹出一次提示，但不影响底部导航回本地菜谱。
 */
@Composable
fun OnlineRecipeListScreen(
    uiState: OnlineSearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onDismissErrorDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(uiState.result) {
        if (uiState.result !is OnlineSearchResult.Idle) {
            keyboardController?.hide()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OnlineSearchHeader(
            uiState = uiState,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (val result = uiState.result) {
                OnlineSearchResult.Idle -> EmptyStateLayout(
                    title = stringResource(R.string.online_search_empty_title),
                    message = stringResource(R.string.online_search_empty_message),
                )

                OnlineSearchResult.Loading -> LoadingStateLayout(
                    message = stringResource(R.string.online_search_loading),
                )

                OnlineSearchResult.Empty -> EmptyStateLayout(
                    title = stringResource(R.string.online_search_no_results_title),
                    message = stringResource(R.string.online_search_no_results_message),
                )

                is OnlineSearchResult.Error -> ErrorStateLayout(
                    title = stringResource(R.string.online_search_error_title),
                    message = result.message,
                    onRetry = onRetry,
                )

                is OnlineSearchResult.Success -> RefreshableContent(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    OnlineSearchResults(
                        recipes = result.recipes,
                        onRecipeClick = onRecipeClick,
                    )
                }
            }
        }
    }

    val dialogMessage = uiState.errorDialogMessage
    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissErrorDialog,
            title = { Text(stringResource(R.string.online_search_network_dialog_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.online_search_network_dialog_message,
                        dialogMessage,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissErrorDialog) {
                    Text(stringResource(CoreR.string.common_got_it))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineSearchHeader(
    uiState: OnlineSearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val isLoading = uiState.result is OnlineSearchResult.Loading
    val isBusy = isLoading || uiState.isRefreshing
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasAutoFocused by rememberSaveable { mutableStateOf(false) }

    // 进入在线搜索页时直接聚焦输入框并弹出键盘，减少一次点击。
    // 用持久标记避免搜索状态变化触发重组后再次抢焦点。
    LaunchedEffect(Unit) {
        if (!hasAutoFocused) {
            focusRequester.requestFocus()
            hasAutoFocused = true
        }
    }

    // 搜索一开始就收起键盘。IME 的 Search 动作不会自动把焦点移出输入框，
    // 仅在点击按钮时 clearFocus 才可靠，因此这里按搜索状态兜底隐藏。
    LaunchedEffect(uiState.result) {
        if (uiState.result !is OnlineSearchResult.Idle) {
            // IME 的 Search 动作后，TextField 仍可能保有焦点并让系统重新弹起键盘；
            // 等一帧稳定后主动释放焦点，再收起 IME。
            delay(120)
            focusRequester.freeFocus()
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_screen_padding),
                vertical = dimensionResource(CoreR.dimen.fridge_space_12),
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_8)),
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    // 搜索期间让输入框暂时不可聚焦，Compose 会主动移除焦点，
                    // 避免 IME 的 Search 动作完成后键盘又被系统重新拉起。
                    .focusProperties { canFocus = !isBusy },
                label = { Text(stringResource(R.string.online_search_query_label)) },
                placeholder = { Text(stringResource(R.string.online_search_query_placeholder)) },
                singleLine = true,
                isError = uiState.queryError != null,
                supportingText = {
                    if (uiState.queryError != null) {
                        Text(uiState.queryError)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusRequester.freeFocus()
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onSearch()
                    },
                ),
            )
            Button(
                onClick = {
                    focusRequester.freeFocus()
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onSearch()
                },
                // 空关键词也允许点击，由 ViewModel 给出即时错误提示，避免“按钮灰着但不知道为什么”。
                enabled = !isBusy,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_8)),
            ) {
                Text(
                    stringResource(
                        when {
                            isLoading -> R.string.online_search_button_searching
                            uiState.isRefreshing -> R.string.online_search_button_refreshing
                            else -> R.string.online_search_button_search
                        },
                    ),
                )
            }
        }
        // 中文关键词翻译提示：让用户知道实际发出去的英文检索词是什么。
        uiState.translatedKeyword?.let { english ->
            Text(
                text = stringResource(
                    R.string.online_search_translated_note,
                    uiState.query.trim(),
                    english,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
        }
        Text(
            text = stringResource(R.string.online_search_data_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
        )
        // 热门关键词：设备没有中文输入法时也能点选搜索；中文词会走翻译链路。
        val hotKeywords = stringArrayResource(R.array.online_search_hot_keywords)
        if (hotKeywords.isNotEmpty()) {
            Text(
                text = stringResource(R.string.online_search_hot_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_8)),
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
                horizontalArrangement = Arrangement.spacedBy(
                    dimensionResource(CoreR.dimen.fridge_space_8),
                ),
                verticalArrangement = Arrangement.spacedBy(
                    dimensionResource(CoreR.dimen.fridge_space_4),
                ),
            ) {
                hotKeywords.forEach { keyword ->
                    AssistChip(
                        onClick = {
                            focusRequester.freeFocus()
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onQueryChange(keyword)
                            onSearch()
                        },
                        enabled = !isBusy,
                        label = { Text(keyword) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineSearchResults(
    recipes: List<OnlineRecipe>,
    onRecipeClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        item {
            Text(
                text = stringResource(R.string.online_search_result_count, recipes.size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(items = recipes, key = { it.id }) { recipe ->
            OnlineRecipeCard(
                recipe = recipe,
                onClick = { onRecipeClick(recipe.id) },
            )
        }
    }
}

@Composable
private fun OnlineRecipeCard(
    recipe: OnlineRecipe,
    onClick: () -> Unit,
) {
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
            Surface(
                modifier = Modifier.size(dimensionResource(R.dimen.main_avatar_size)),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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
                Text(
                    text = "${recipe.category} · ${recipe.area}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
                )
                Text(
                    text = stringResource(
                        R.string.recipe_meta_counts,
                        recipe.ingredients.size,
                        recipe.steps.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
                )
            }

            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_8)))

            Text(
                text = stringResource(R.string.online_search_chevron),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
