package com.receitasfacil.app.ui.recipelist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

/** Define de onde a lista vem. */
sealed interface ListMode {
    data class Subcategoria(val id: String) : ListMode
    data object Minhas : ListMode
}

@Composable
fun RecipeListScreen(
    mode: ListMode,
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    vm: RecipeListViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    fun carregar() = when (mode) {
        is ListMode.Subcategoria -> vm.carregarSubcategoria(mode.id)
        ListMode.Minhas -> vm.carregarMinhas()
    }

    LifecycleResumeEffect(mode) {
        carregar()
        onPauseOrDispose { }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar",
                onClick = onBack,
                container = MaterialTheme.colorScheme.primary,
                tint = Ink
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = state.titulo.ifBlank { " " },
                style = MaterialTheme.typography.headlineSmall
            )
        }

        when {
            state.loading && state.receitas.isEmpty() -> LoadingBox()
            state.erro != null && state.receitas.isEmpty() ->
                ErrorState(message = state.erro.orEmpty(), onRetry = ::carregar)
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (state.receitas.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            emoji = "🍳",
                            message = when (mode) {
                                is ListMode.Subcategoria -> "Nenhuma receita cadastrada nesta subcategoria ainda."
                                ListMode.Minhas -> "Você ainda não publicou nenhuma receita."
                            }
                        )
                    }
                } else {
                    items(state.receitas, key = { it.id }) { receita ->
                        RecipeCard(receita = receita, onClick = { onOpenRecipe(receita.id) })
                    }
                }
            }
        }
    }
}
