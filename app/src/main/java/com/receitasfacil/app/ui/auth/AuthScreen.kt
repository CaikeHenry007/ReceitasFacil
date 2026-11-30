package com.receitasfacil.app.ui.auth

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.receitasfacil.app.ui.components.AppTextField
import com.receitasfacil.app.ui.components.PrimaryButton
import com.receitasfacil.app.ui.theme.ErrorRed
import com.receitasfacil.app.ui.theme.Ink
import com.receitasfacil.app.ui.theme.YellowDark
import com.receitasfacil.app.ui.theme.YellowLight

@Composable
fun AuthScreen(vm: AuthViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Círculos decorativos no fundo (referência visual do layout)
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(YellowLight, radius = size.width * 0.55f, center = Offset(size.width * 0.05f, size.height * 0.02f))
            drawCircle(YellowLight.copy(alpha = 0.7f), radius = size.width * 0.45f, center = Offset(size.width * 0.95f, size.height * 0.98f))
            drawCircle(YellowDark, radius = 9.dp.toPx(), center = Offset(size.width * 0.82f, size.height * 0.07f))
            drawCircle(YellowDark, radius = 6.dp.toPx(), center = Offset(size.width * 0.9f, size.height * 0.12f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text("🍲", fontSize = 56.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildAnnotatedString {
                    append("Receitas ")
                    withStyle(SpanStyle(color = YellowDark)) { append("Fácil") }
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Compartilhe, descubra e avalie receitas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            ModeToggle(modoLogin = state.modoLogin, onChange = vm::setModoLogin)

            Spacer(Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!state.modoLogin) {
                        AppTextField(
                            value = state.nome,
                            onValueChange = vm::onNome,
                            label = "Nome",
                            error = state.nomeErro,
                            leadingIcon = Icons.Rounded.Person
                        )
                    }
                    AppTextField(
                        value = state.email,
                        onValueChange = vm::onEmail,
                        label = "E-mail",
                        error = state.emailErro,
                        keyboardType = KeyboardType.Email,
                        leadingIcon = Icons.Rounded.Mail
                    )
                    AppTextField(
                        value = state.senha,
                        onValueChange = vm::onSenha,
                        label = "Senha",
                        error = state.senhaErro,
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        imeAction = if (state.modoLogin) ImeAction.Done else ImeAction.Next
                    )
                    if (!state.modoLogin) {
                        AppTextField(
                            value = state.confirmarSenha,
                            onValueChange = vm::onConfirmar,
                            label = "Confirmar senha",
                            error = state.confirmarErro,
                            isPassword = true,
                            leadingIcon = Icons.Rounded.Lock,
                            imeAction = ImeAction.Done
                        )
                    }

                    state.erro?.let {
                        Text(it, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                    }
                    state.info?.let {
                        Text(it, color = Ink, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(
                        text = if (state.modoLogin) "Entrar" else "Criar conta",
                        onClick = vm::enviar,
                        loading = state.loading
                    )
                }
            }
        }
    }
}

/** Alternância "Entrar | Cadastrar" dentro da mesma tela. */
@Composable
private fun ModeToggle(modoLogin: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(Modifier.padding(4.dp)) {
            ToggleOption("Entrar", selected = modoLogin) { onChange(true) }
            ToggleOption("Cadastrar", selected = !modoLogin) { onChange(false) }
        }
    }
}

@Composable
private fun ToggleOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 32.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Ink else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
