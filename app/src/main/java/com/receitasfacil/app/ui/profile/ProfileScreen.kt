package com.receitasfacil.app.ui.profile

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.receitasfacil.app.data.model.Usuario
import com.receitasfacil.app.ui.components.AppTextField
import com.receitasfacil.app.ui.components.Avatar
import com.receitasfacil.app.ui.components.ErrorState
import com.receitasfacil.app.ui.components.LoadingBox
import com.receitasfacil.app.ui.theme.ErrorRed
import com.receitasfacil.app.ui.theme.Ink

@Composable
fun ProfileScreen(
    onOpenMyRecipes: () -> Unit,
    vm: ProfileViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editando by remember { mutableStateOf(false) }
    var confirmandoSaida by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.trocarFoto(uri)
    }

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

    val usuario = state.usuario

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        when {
            state.loading && usuario == null -> LoadingBox()
            usuario == null -> ErrorState(message = state.erro ?: "Não foi possível carregar o perfil.", onRetry = vm::carregar)
            else -> ProfileContent(
                usuario = usuario,
                receitas = state.receitasPublicadas,
                avaliacoes = state.avaliacoesFeitas,
                salvando = state.salvando,
                onTrocarFoto = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onEditar = { editando = true },
                onMinhasReceitas = onOpenMyRecipes,
                onSair = { confirmandoSaida = true }
            )
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (editando && usuario != null) {
        EditNameDialog(
            nomeInicial = usuario.nome,
            onDismiss = { editando = false },
            onSave = { nome ->
                editando = false
                vm.salvarNome(nome)
            }
        )
    }

    if (confirmandoSaida) {
        AlertDialog(
            onDismissRequest = { confirmandoSaida = false },
            title = { Text("Encerrar sessão?") },
            text = { Text("Você precisará entrar novamente para acessar suas receitas.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoSaida = false
                    vm.sair()
                }) { Text("Sair", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoSaida = false }) { Text("Cancelar", color = Ink) }
            }
        )
    }
}

@Composable
private fun ProfileContent(
    usuario: Usuario,
    receitas: Int,
    avaliacoes: Int,
    salvando: Boolean,
    onTrocarFoto: () -> Unit,
    onEditar: () -> Unit,
    onMinhasReceitas: () -> Unit,
    onSair: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Perfil", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))

        // Avatar com botão de câmera
        Box(contentAlignment = Alignment.BottomEnd) {
            Avatar(nome = usuario.nome, fotoUrl = usuario.fotoPerfil, size = 112.dp)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Ink)
                    .clickable(onClick = onTrocarFoto),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PhotoCamera,
                    contentDescription = "Trocar foto de perfil",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(usuario.nome.ifBlank { "Sem nome" }, style = MaterialTheme.typography.headlineSmall)
        Text(
            usuario.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard("Receitas publicadas", receitas, Modifier.weight(1f))
            StatCard("Avaliações realizadas", avaliacoes, Modifier.weight(1f))
        }

        Spacer(Modifier.height(24.dp))
        ActionRow(Icons.Rounded.Edit, "Editar perfil", onEditar)
        Spacer(Modifier.height(12.dp))
        ActionRow(Icons.AutoMirrored.Rounded.MenuBook, "Minhas receitas", onMinhasReceitas)
        Spacer(Modifier.height(12.dp))
        ActionRow(Icons.AutoMirrored.Rounded.Logout, "Sair", onSair, destaque = ErrorRed)

        if (salvando) {
            Spacer(Modifier.height(16.dp))
            Text("Salvando...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatCard(rotulo: String, valor: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(vertical = 20.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = Ink)
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    texto: String,
    onClick: () -> Unit,
    destaque: Color = Ink
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = destaque, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(16.dp))
            Text(texto, style = MaterialTheme.typography.titleMedium, color = destaque)
        }
    }
}

@Composable
private fun EditNameDialog(nomeInicial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var nome by remember { mutableStateOf(nomeInicial) }
    val invalido = nome.isBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar perfil") },
        text = {
            AppTextField(
                value = nome,
                onValueChange = { nome = it },
                label = "Nome",
                error = if (invalido) "Informe seu nome" else null
            )
        },
        confirmButton = {
            TextButton(enabled = !invalido, onClick = { onSave(nome) }) {
                Text("Salvar", fontWeight = FontWeight.Bold, color = Ink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Ink) }
        }
    )
}
