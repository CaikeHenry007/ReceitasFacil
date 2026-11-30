package com.receitasfacil.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.receitasfacil.app.ui.auth.AuthScreen
import com.receitasfacil.app.ui.components.AppBottomBar
import com.receitasfacil.app.ui.components.BottomItem
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.detail.DetailScreen
import com.receitasfacil.app.ui.favorites.FavoritesScreen
import com.receitasfacil.app.ui.home.HomeScreen
import com.receitasfacil.app.ui.profile.ProfileScreen
import com.receitasfacil.app.ui.publish.PublishScreen
import com.receitasfacil.app.ui.recipelist.ListMode
import com.receitasfacil.app.ui.recipelist.RecipeListScreen

/** Rotas do app (Navigation Compose). */
object Routes {
    const val HOME = "home"
    const val PUBLISH = "publish"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"

    const val LIST = "list/{subId}"
    const val MY_RECIPES = "my_recipes"
    const val DETAIL = "detail/{id}"
    const val EDIT = "edit/{id}"

    fun list(subcategoriaId: String) = "list/$subcategoriaId"
    fun detail(id: String) = "detail/$id"
    fun edit(id: String) = "edit/$id"
}

private val bottomItems = listOf(
    BottomItem(Routes.HOME, Routes.HOME, "Início", Icons.Rounded.Home),
    BottomItem(Routes.PUBLISH, Routes.PUBLISH, "Publicar", Icons.Rounded.Add),
    BottomItem(Routes.FAVORITES, Routes.FAVORITES, "Favoritos", Icons.Rounded.Bookmark),
    BottomItem(Routes.PROFILE, Routes.PROFILE, "Perfil", Icons.Rounded.Person)
)

private val tabRoutes = bottomItems.map { it.pattern }.toSet()

/**
 * Raiz da navegação: decide entre carregando, autenticação e app principal
 * conforme a sessão do Supabase Auth.
 */
@Composable
fun AppNavigation(session: SessionViewModel = viewModel()) {
    val estado by session.state.collectAsStateWithLifecycle()

    when (estado) {
        SessionState.Loading -> LoadingBox()
        SessionState.LoggedOut -> AuthScreen()
        SessionState.LoggedIn -> MainNavHost()
    }
}

@Composable
private fun MainNavHost() {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val rotaAtual = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Cada tela cuida dos próprios insets (a foto do detalhe vai até a borda)
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (rotaAtual in tabRoutes) {
                AppBottomBar(
                    items = bottomItems,
                    currentPattern = rotaAtual,
                    onSelect = { item -> nav.navigateToTab(item.destination) }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenSubcategoria = { nav.navigate(Routes.list(it)) },
                    onOpenRecipe = { nav.navigate(Routes.detail(it)) }
                )
            }

            composable(Routes.LIST) { entry ->
                RecipeListScreen(
                    mode = ListMode.Subcategoria(entry.arguments?.getString("subId").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onOpenRecipe = { nav.navigate(Routes.detail(it)) }
                )
            }

            composable(Routes.MY_RECIPES) {
                RecipeListScreen(
                    mode = ListMode.Minhas,
                    onBack = { nav.popBackStack() },
                    onOpenRecipe = { nav.navigate(Routes.detail(it)) }
                )
            }

            composable(Routes.DETAIL) { entry ->
                DetailScreen(
                    recipeId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.edit(it)) }
                )
            }

            composable(Routes.PUBLISH) {
                PublishScreen(
                    editId = null,
                    onBack = null,
                    onSaved = { id -> nav.navigate(Routes.detail(id)) }
                )
            }

            composable(Routes.EDIT) { entry ->
                PublishScreen(
                    editId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(onOpenRecipe = { nav.navigate(Routes.detail(it)) })
            }

            composable(Routes.PROFILE) {
                ProfileScreen(onOpenMyRecipes = { nav.navigate(Routes.MY_RECIPES) })
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
