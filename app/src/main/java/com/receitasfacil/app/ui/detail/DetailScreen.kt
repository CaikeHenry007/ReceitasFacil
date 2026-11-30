package com.receitasfacil.app.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.receitasfacil.app.data.model.ReceitaDetalhe
import com.receitasfacil.app.ui.components.CircleIconButton
import com.receitasfacil.app.ui.components.ErrorState
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.components.PrimaryButton
import com.receitasfacil.app.ui.components.RatingPill
import com.receitasfacil.app.ui.components.StarRating
import com.receitasfacil.app.ui.theme.ErrorRed
import com.receitasfacil.app.ui.theme.Grey
import com.receitasfacil.app.ui.theme.Ink
import com.receitasfacil.app.ui.theme.YellowDark
import com.receitasfacil.app.util.formatNota

@Composable
fun DetailScreen(
    recipeId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    vm: DetailViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var mostrarAvaliacao by remember { mutableStateOf(false) }
    var mostrarExclusao by remember { mutableStateOf(false) }

    // recarrega ao voltar (ex.: depois de editar a receita)
    LifecycleResumeEffect(recipeId) {
        vm.carregar(recipeId)
        onPauseOrDispose { }
    }
    LaunchedEffect(state.excluida) {
        if (state.excluida) onBack()
    }
    LaunchedEffect(state.mensagem) {
        state.mensagem?.let {
            snackbar.showSnackbar(it)
            vm.mensagemExibida()
        }
    }

    val receita = state.receita

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        when {
            state.loading && receita == null -> LoadingBox()
            receita == null -> ErrorState(
                message = state.erro ?: "Receita não encontrada.",
                onRetry = { vm.carregar(recipeId) }
            )
            else -> DetailContent(receita, state, vm, onAvaliar = { mostrarAvaliacao = true })
        }

        // Botões sobre a foto: voltar (amarelo) e ações (branco), como na referência
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar",
                onClick = onBack,
                container = MaterialTheme.colorScheme.primary
            )
            if (receita != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.isOwner) {
                        CircleIconButton(Icons.Rounded.Edit, "Editar receita", onClick = { onEdit(receita.id) })
                        CircleIconButton(Icons.Rounded.Delete, "Excluir receita", onClick = { mostrarExclusao = true }, tint = ErrorRed)
                    }
                    CircleIconButton(
                        icon = if (state.favorito) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (state.favorito) "Remover dos favoritos" else "Favoritar",
                        onClick = vm::alternarFavorito
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }

    if (mostrarAvaliacao) {
        RatingDialog(
            notaInicial = state.minhaAvaliacao?.nota ?: 0,
            comentarioInicial = state.minhaAvaliacao?.comentario.orEmpty(),
            onDismiss = { mostrarAvaliacao = false },
            onSubmit = { nota, comentario ->
                mostrarAvaliacao = false
                vm.enviarAvaliacao(nota, comentario)
            }
        )
    }

    if (mostrarExclusao) {
        AlertDialog(
            onDismissRequest = { mostrarExclusao = false },
            title = { Text("Excluir receita?") },
            text = { Text("Esta ação não pode ser desfeita. Avaliações e favoritos dessa receita também serão removidos.") },
            confirmButton = {
                TextButton(onClick = {
                    mostrarExclusao = false
                    vm.excluirReceita()
                }) { Text("Excluir", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { mostrarExclusao = false }) { Text("Cancelar", color = Ink) }
            }
        )
    }
}

@Composable
private fun DetailContent(
    receita: ReceitaDetalhe,
    state: DetailUiState,
    vm: DetailViewModel,
    onAvaliar: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Foto da receita
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (receita.imagem.isNullOrBlank()) {
                Text("🍽️", fontSize = 72.sp)
            } else {
                AsyncImage(
                    model = receita.imagem,
                    contentDescription = receita.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // "Folha" branca arredondada sobreposta à foto
        Surface(
            modifier = Modifier.offset(y = (-32).dp),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
                // Título + nota média
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = receita.titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    RatingPill(receita.notaMedia, Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOf(receita.categoria, receita.subcategoria)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "por ${receita.autor}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                receita.descricao?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(20.dp))

                // Pílulas de informação (tempo, porções, nota, avaliações)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatPill(Icons.Rounded.Schedule, "${receita.tempoPreparo}", "min")
                    StatPill(Icons.Rounded.Group, receita.porcoes.toString().padStart(2, '0'), "porções")
                    StatPill(Icons.Rounded.Star, receita.notaMedia.formatNota(), "nota")
                    StatPill(Icons.Rounded.StarBorder, "${receita.totalAvaliacoes}", "avaliações")
                }

                // Ingredientes (checklist)
                Spacer(Modifier.height(28.dp))
                ChecklistHeader(
                    titulo = "Ingredientes",
                    marcados = state.ingredientesMarcados.size,
                    total = receita.ingredientes.size
                )
                receita.ingredientesOrdenados.forEach { ing ->
                    ChecklistRow(
                        texto = ing.descricao,
                        marcado = ing.id in state.ingredientesMarcados,
                        onToggle = { vm.alternarIngrediente(ing.id) }
                    )
                }

                // Modo de preparo (checklist)
                Spacer(Modifier.height(24.dp))
                ChecklistHeader(
                    titulo = "Modo de preparo",
                    marcados = state.passosMarcados.size,
                    total = receita.preparo.size
                )
                receita.passosOrdenados.forEachIndexed { i, passo ->
                    ChecklistRow(
                        texto = "${i + 1}. ${passo.etapa}",
                        marcado = passo.id in state.passosMarcados,
                        onToggle = { vm.alternarPasso(passo.id) }
                    )
                }

                // Avaliações
                Spacer(Modifier.height(28.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(20.dp))
                Text("Avaliações", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = receita.notaMedia.formatNota(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        StarRating(value = Math.round(receita.notaMedia).toInt())
                        Text(
                            text = when (receita.totalAvaliacoes) {
                                0 -> "Sem avaliações"
                                1 -> "1 avaliação"
                                else -> "${receita.totalAvaliacoes} avaliações"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = if (state.minhaAvaliacao == null) "Avaliar receita" else "Editar minha avaliação",
                    onClick = onAvaliar,
                    loading = state.enviandoAvaliacao
                )

                Spacer(Modifier.height(16.dp))
                if (receita.avaliacoes.isEmpty()) {
                    Text(
                        "Seja o primeiro a avaliar esta receita.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    receita.avaliacoes.forEach { av ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(av.autor, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StarRating(value = av.nota, size = 16.dp)
                                }
                                av.comentario?.takeIf { it.isNotBlank() }?.let {
                                    Spacer(Modifier.height(6.dp))
                                    Text(it, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // espaço compensando o deslocamento da folha + barra de navegação
                Spacer(Modifier.height(56.dp))
            }
        }
    }
}

/** Cápsula amarela com ícone em círculo branco (estilo da referência). */
@Composable
private fun StatPill(icon: ImageVector, valor: String, rotulo: String) {
    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(37.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(valor, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = Ink)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ChecklistHeader(titulo: String, marcados: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (total > 0) {
            Text(
                text = "$marcados/$total",
                style = MaterialTheme.typography.labelMedium,
                color = Grey
            )
        }
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun ChecklistRow(texto: String, marcado: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = marcado,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = Ink,
                uncheckedColor = YellowDark
            )
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = if (marcado) TextDecoration.LineThrough else TextDecoration.None,
            color = if (marcado) Grey else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

@Composable
private fun RatingDialog(
    notaInicial: Int,
    comentarioInicial: String,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var nota by remember { mutableIntStateOf(notaInicial) }
    var comentario by remember { mutableStateOf(comentarioInicial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Avaliar receita") },
        text = {
            Column {
                StarRating(value = nota, size = 40.dp, onChange = { nota = it })
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = comentario,
                    onValueChange = { comentario = it },
                    label = { Text("Comentário (opcional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YellowDark,
                        focusedLabelColor = Ink,
                        cursorColor = Ink
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = nota >= 1,
                onClick = { onSubmit(nota, comentario.trim()) }
            ) { Text("Enviar", fontWeight = FontWeight.Bold, color = Ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Ink) }
        }
    )
}
