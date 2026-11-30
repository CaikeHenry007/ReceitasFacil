package com.receitasfacil.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.receitasfacil.app.data.model.Subcategoria
import com.receitasfacil.app.ui.components.Avatar
import com.receitasfacil.app.ui.components.EmptyState
import com.receitasfacil.app.ui.components.ErrorState
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.components.RecipeCard
import com.receitasfacil.app.ui.theme.ErrorRed
import com.receitasfacil.app.ui.theme.Grey
import com.receitasfacil.app.ui.theme.Ink
import com.receitasfacil.app.ui.theme.YellowDark
import com.receitasfacil.app.util.emojiDaSubcategoria

@Composable
fun HomeScreen(
    onOpenSubcategoria: (String) -> Unit,
    onOpenRecipe: (String) -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    // recarrega sempre que a tela volta ao primeiro plano
    LifecycleResumeEffect(Unit) {
        vm.carregar()
        onPauseOrDispose { }
    }

    when {
        state.loading && state.categorias.isEmpty() -> LoadingBox()
        state.erro != null && state.categorias.isEmpty() ->
            ErrorState(message = state.erro.orEmpty(), onRetry = vm::carregar)
        else -> HomeContent(state, vm, onOpenSubcategoria, onOpenRecipe)
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    vm: HomeViewModel,
    onOpenSubcategoria: (String) -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    val buscando = state.query.isNotBlank()
    val lista = if (buscando) state.resultados else state.populares

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Cabeçalho: avatar, saudação, título e busca
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Avatar(nome = state.nome, fotoUrl = state.fotoPerfil)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Olá, ${state.nome.trim().substringBefore(' ').ifBlank { "chef" }}!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildAnnotatedString {
                        append("Receitas fáceis,\npara fazer em ")
                        withStyle(SpanStyle(color = YellowDark)) { append("casa") }
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(20.dp))
                SearchField(query = state.query, onChange = vm::onQueryChange)
                state.erro?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!buscando) {
            // Seletor de categoria (Doces / Salgadas)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Categorias", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.categorias.forEach { categoria ->
                            CategoryPill(
                                nome = categoria.nome,
                                selected = categoria.id == state.categoriaId,
                                icon = if (categoria.nome.startsWith("Doce", ignoreCase = true)) {
                                    Icons.Rounded.Cake
                                } else {
                                    Icons.Rounded.Restaurant
                                },
                                onClick = { vm.selecionarCategoria(categoria.id) }
                            )
                        }
                    }
                }
            }

            // Subcategorias da categoria escolhida
            item(span = { GridItemSpan(maxLineSpan) }) {
                SubcategoryRow(
                    subcategorias = state.subcategoriasDaCategoria,
                    onClick = onOpenSubcategoria
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (buscando) "Resultados" else "Receitas populares",
                    style = MaterialTheme.typography.titleLarge
                )
                if (state.buscando) {
                    Spacer(Modifier.width(12.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = YellowDark
                    )
                }
            }
        }

        if (lista.isEmpty() && !state.buscando) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    emoji = if (buscando) "🔍" else "🍳",
                    message = if (buscando) {
                        "Nenhuma receita encontrada para \"${state.query}\"."
                    } else {
                        "Ainda não há receitas cadastradas. Seja o primeiro a publicar!"
                    }
                )
            }
        } else {
            items(lista, key = { it.id }) { receita ->
                RecipeCard(receita = receita, onClick = { onOpenRecipe(receita.id) })
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Buscar receita") },
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Grey) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = Grey)
                }
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Ink
        )
    )
}

@Composable
private fun CategoryPill(nome: String, selected: Boolean, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(nome, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** Fileira de círculos com emoji, no estilo dos ícones de categoria do layout de referência. */
@Composable
private fun SubcategoryRow(subcategorias: List<Subcategoria>, onClick: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(subcategorias, key = { it.id }) { sub ->
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onClick(sub.id) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emojiDaSubcategoria(sub.nome), fontSize = 28.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = sub.nome,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
