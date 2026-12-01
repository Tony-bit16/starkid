package com.fridge.main.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fridge.main.R
import com.fridge.main.ui.common.AppErrorHandler
import com.fridge.main.ui.common.safeNavigate
import com.fridge.main.ui.common.safeNavigateUp
import com.fridge.main.ui.navigation.FridgeNavHost
import com.fridge.main.ui.navigation.Routes
import com.fridge.core.R as CoreR

/**
 * 主 App 的唯一 Activity 内容：Scaffold 统一管理顶栏、底部导航与页面容器。
 *
 * 底部导航只在三个一级页面（食材 / 本地菜谱 / 在线搜索）显示；
 * 详情页、新增页显示返回按钮。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FridgeApp(openIngredientsSignal: Int = 0) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // 统一收集跳转等非数据层异常，使用根 Scaffold 的 Snackbar 提示。
    LaunchedEffect(Unit) {
        AppErrorHandler.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // 通知点击统一回到食材库：清掉详情/新增页，避免返回时又回到旧页面。
    LaunchedEffect(openIngredientsSignal) {
        if (openIngredientsSignal > 0) {
            navController.safeNavigate(Routes.INGREDIENTS) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val isIngredients = currentRoute == Routes.INGREDIENTS
    val isRecipes = currentRoute == Routes.RECIPES
    val isOnline = currentRoute == Routes.ONLINE_RECIPES
    val isTopLevel = isIngredients || isRecipes || isOnline

    val title = when (currentRoute) {
        Routes.INGREDIENTS -> stringResource(R.string.main_title_ingredients)
        Routes.ADD_INGREDIENT -> stringResource(R.string.main_title_add_ingredient)
        Routes.INGREDIENT_DETAIL -> stringResource(R.string.main_title_ingredient_detail)
        Routes.RECIPES -> stringResource(R.string.main_title_recipes)
        Routes.ADD_RECIPE -> stringResource(R.string.main_title_add_recipe)
        Routes.RECIPE_DETAIL -> stringResource(R.string.main_title_recipe_detail)
        Routes.ONLINE_RECIPES -> stringResource(R.string.main_title_online_search)
        Routes.ONLINE_RECIPE_DETAIL -> stringResource(R.string.main_title_online_recipe_detail)
        Routes.SETTINGS -> stringResource(CoreR.string.common_settings)
        Routes.ABOUT -> stringResource(CoreR.string.common_about)
        else -> stringResource(R.string.app_name)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    if (!isTopLevel) {
                        TextButton(
                            onClick = { navController.safeNavigateUp() },
                            modifier = Modifier.padding(
                                start = dimensionResource(CoreR.dimen.fridge_space_4),
                            ),
                        ) {
                            Text(stringResource(CoreR.string.common_back))
                        }
                    }
                },
                actions = {
                    if (isIngredients) {
                        TextButton(onClick = { navController.safeNavigate(Routes.SETTINGS) }) {
                            Text(stringResource(CoreR.string.common_settings))
                        }
                        TextButton(onClick = { navController.safeNavigate(Routes.ADD_INGREDIENT) }) {
                            Text(stringResource(R.string.nav_action_add))
                        }
                    }
                    if (isRecipes) {
                        TextButton(onClick = { navController.safeNavigate(Routes.ADD_RECIPE) }) {
                            Text(stringResource(R.string.nav_action_add))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = isIngredients,
                        onClick = { navController.navigateTopLevel(Routes.INGREDIENTS) },
                        icon = {
                            Text(
                                text = stringResource(R.string.nav_icon_ingredients),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        label = { Text(stringResource(R.string.main_title_ingredients)) },
                    )
                    NavigationBarItem(
                        selected = isRecipes,
                        onClick = { navController.navigateTopLevel(Routes.RECIPES) },
                        icon = {
                            Text(
                                text = stringResource(R.string.nav_icon_recipes),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        label = { Text(stringResource(R.string.main_title_recipes)) },
                    )
                    NavigationBarItem(
                        selected = isOnline,
                        onClick = { navController.navigateTopLevel(Routes.ONLINE_RECIPES) },
                        icon = {
                            Text(
                                text = stringResource(R.string.nav_icon_search),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        label = { Text(stringResource(R.string.main_title_online_search)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        FridgeNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/**
 * 一级页面切换：保留各自的滚动位置，不叠加返回栈。
 *
 * `popUpTo(startDestination)` 防止反复点击底部导航把返回栈越堆越深。
 */
private fun NavHostController.navigateTopLevel(route: String) {
    safeNavigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
