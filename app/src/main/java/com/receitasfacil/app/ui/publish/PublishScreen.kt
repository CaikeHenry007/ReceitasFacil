package com.receitasfacil.app.ui.publish

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.receitasfacil.app.ui.components.AppTextField
import com.receitasfacil.app.ui.components.CircleIconButton
import com.receitasfacil.app.ui.components.ErrorState
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.components.PrimaryButton
import com.receitasfacil.app.ui.theme.ErrorRed
import com.receitasfacil.app.ui.theme.Ink
import com.receitasfacil.app.ui.theme.YellowDark

/**
 * @param editId  id da receita a editar, ou null para criar uma nova.
 * @param onBack  se nulo (aba "Publicar"), o botão voltar não é exibido.
 * @param onSaved chamado com o id da receita depois de salvar.
 */
@Composable
fun PublishScreen(
    editId: String?,
    onBack: (() -> Unit)?,
    onSaved: (String) -> Unit,
    vm: PublishViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        vm.onImagem(uri)
    }

    LaunchedEffect(editId) { vm.iniciar(editId) }
    LaunchedEffect(state.idSalvo) {
        state.idSalvo?.let { id ->
            vm.consumirSalvo()
            onSaved(id)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    onClick = onBack,
                    container = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(16.dp))
            }
            Text(
                text = if (state.editId == null) "Nova receita" else "Editar receita",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        when {
            state.loading -> LoadingBox()
            state.erroCarga != null -> ErrorState(
                message = state.erroCarga.orEmpty(),
                onRetry = { vm.iniciar(editId) }
            )
            else -> PublishForm(
                state = state,
                vm = vm,
                onPickImage = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }
    }
}

@Composable
private fun PublishForm(state: PublishUiState, vm: PublishViewModel, onPickImage: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PhotoPicker(model = state.imagemUri ?: state.imagemAtual, onClick = onPickImage)

        AppTextField(
            value = state.titulo,
            onValueChange = vm::onTitulo,
            label = "Nome da receita",
            error = state.erros["titulo"]
        )
        AppTextField(
            value = state.descricao,
            onValueChange = vm::onDescricao,
            label = "Descrição (opcional)",
            singleLine = false,
            minLines = 3
        )

        Dropdown(
            label = "Categoria",
            selecionado = state.categoriaNome,
            opcoes = state.categorias.map { it.id to it.nome },
            onSelect = vm::onCategoria,
            error = state.erros["categoria"]
        )
        Dropdown(
            label = "Subcategoria",
            selecionado = state.subcategoriaNome,
            opcoes = state.subcategoriasDaCategoria.map { it.id to it.nome },
            onSelect = vm::onSubcategoria,
            error = state.erros["subcategoria"],
            enabled = state.categoriaId != null
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                value = state.tempo,
                onValueChange = vm::onTempo,
                label = "Tempo (min)",
                keyboardType = KeyboardType.Number,
                error = state.erros["tempo"],
                modifier = Modifier.weight(1f)
            )
            AppTextField(
                value = state.porcoes,
                onValueChange = vm::onPorcoes,
                label = "Porções",
                keyboardType = KeyboardType.Number,
                error = state.erros["porcoes"],
                modifier = Modifier.weight(1f)
            )
        }

        // Ingredientes dinâmicos
        SectionTitle("Ingredientes")
        state.ingredientes.forEachIndexed { i, texto ->
            Row(verticalAlignment = Alignment.Top) {
                AppTextField(
                    value = texto,
                    onValueChange = { vm.setIngrediente(i, it) },
                    label = "Ingrediente ${i + 1}",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { vm.removerIngrediente(i) },
                    enabled = state.ingredientes.size > 1,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remover ingrediente ${i + 1}")
                }
            }
        }
        FieldError(state.erros["ingredientes"])
        AddButton("Adicionar ingrediente", vm::addIngrediente)

        // Etapas dinâmicas
        SectionTitle("Modo de preparo")
        state.passos.forEachIndexed { i, texto ->
            Row(verticalAlignment = Alignment.Top) {
                AppTextField(
                    value = texto,
                    onValueChange = { vm.setPasso(i, it) },
                    label = "Etapa ${i + 1}",
                    singleLine = false,
                    minLines = 2,
                    imeAction = ImeAction.Default,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { vm.removerPasso(i) },
                    enabled = state.passos.size > 1,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remover etapa ${i + 1}")
                }
            }
        }
        FieldError(state.erros["passos"])
        AddButton("Adicionar etapa", vm::addPasso)

        state.erro?.let {
            Text(it, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = if (state.editId == null) "Publicar receita" else "Salvar alterações",
            onClick = vm::salvar,
            loading = state.salvando
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhotoPicker(model: Any?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (model == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📷", fontSize = 40.sp)
                Spacer(Modifier.height(6.dp))
                Text("Adicionar foto da receita", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Ink)
            }
        } else {
            AsyncImage(
                model = model,
                contentDescription = "Foto da receita",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    "Trocar foto",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(texto: String) {
    Spacer(Modifier.height(8.dp))
    Text(texto, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun FieldError(msg: String?) {
    if (msg != null) Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun AddButton(texto: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = Ink)
        Spacer(Modifier.width(6.dp))
        Text(texto, color = Ink, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Dropdown(
    label: String,
    selecionado: String,
    opcoes: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    error: String?,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = selecionado,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            isError = error != null,
            supportingText = error?.let { msg -> { Text(msg) } },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = YellowDark,
                focusedLabelColor = Ink
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            opcoes.forEach { (id, nome) ->
                DropdownMenuItem(
                    text = { Text(nome) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    }
                )
            }
        }
    }
}
