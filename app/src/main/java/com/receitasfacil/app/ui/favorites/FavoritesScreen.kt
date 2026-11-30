package com.receitasfacil.app.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.receitasfacil.app.ui.components.CircleIconButton
import com.receitasfacil.app.ui.components.EmptyState
import com.receitasfacil.app.ui.components.ErrorState
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.components.RecipeCard
import com.receitasfacil.app.ui.theme.Ink

@Composable
fun FavoritesScreen(
    onOpenRecipe: (String) -> Unit,
    vm: FavoritesViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        vm.carregar()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.mensagem) {
        state.mensagem?.let {
            snackbar.showSnackbar(it)
            vm.mensagemExibida()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        when {
            state.loading && state.receitas.isEmpty() -> LoadingBox()
            state.erro != null && state.receitas.isEmpty() ->
                ErrorState(message = state.erro.orEmpty(), onRetry = vm::carregar)
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Favoritos", style = MaterialTheme.typography.headlineMedium)
                }
                if (state.receitas.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            emoji = "🔖",
                            message = "Você ainda não tem receitas favoritas. Toque no marcador dentro de uma receita para salvá-la aqui."
                        )
                    }
                } else {
                    items(state.receitas, key = { it.id }) { receita ->
                        RecipeCard(
                            receita = receita,
                            onClick = { onOpenRecipe(receita.id) },
                            overlay = {
                                CircleIconButton(
                                    icon = Icons.Rounded.Bookmark,
                                    contentDescription = "Remover dos favoritos",
                                    onClick = { vm.remover(receita.id) },
                                    container = MaterialTheme.colorScheme.primary,
                                    tint = Ink,
                                    size = 36.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
