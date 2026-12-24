package tech.essentialsoftware.etter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tech.essentialsoftware.etter.agent.LocalAgent
import tech.essentialsoftware.etter.avatar.AnimatedAvatar
import tech.essentialsoftware.etter.avatar.AvatarState
import tech.essentialsoftware.etter.data.SettingsStore

private data class ChatBubble(
    val text: String,
    val fromUser: Boolean,
)

private val BackgroundBrush = Brush.verticalGradient(
    listOf(Color(0xFF0B0612), Color(0xFF1A0B2E), Color(0xFF0B0612)),
)

private val UserBubbleBrush = Brush.linearGradient(
    listOf(Color(0xFF8F7BFF), Color(0xFFC86DD7)),
)

private val Suggestions = listOf(
    "Resume mi día",
    "Envíame un mensaje por Matrix",
    "¿Qué tareas locales puedes hacer?",
)

@Composable
fun EtterApp(settings: SettingsStore) {
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(ChatBubble("Hola. Soy Etter, tu asistente local. ¿En qué te ayudo?", fromUser = false)),
        )
    }
    var avatarState by remember { mutableStateOf(AvatarState.Idle) }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var agent by remember { mutableStateOf<LocalAgent?>(null) }
    val listState = rememberLazyListState()

    fun send(text: String = input) {
        val clean = text.trim()
        if (clean.isEmpty() || busy) return
        messages = messages + ChatBubble(clean, fromUser = true)
        input = ""
        busy = true
        avatarState = AvatarState.Thinking
        scope.launch {
            try {
                val answer = withContext(Dispatchers.IO) {
                    val localAgent = agent ?: LocalAgent(settings).also { agent = it }
                    localAgent.chat(clean)
                }
                messages = messages + ChatBubble(answer, fromUser = false)
                avatarState = AvatarState.Success
                scope.launch {
                    delay(1_200)
                    avatarState = AvatarState.Idle
                }
            } catch (error: Exception) {
                messages = messages + ChatBubble(error.message ?: "Error local", fromUser = false)
                avatarState = AvatarState.Error
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(messages.size) {
        listState.animateScrollToItem(messages.lastIndex)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Etter",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    AnimatedAvatar(
                        state = avatarState,
                        modifier = Modifier.size(168.dp),
                    )
                }
                Text(
                    text = statusLabel(avatarState),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(messages) { bubble ->
                    MessageRow(bubble)
                }
                if (messages.size == 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Suggestions.forEach { suggestion ->
                                AssistChip(
                                    onClick = { send(suggestion) },
                                    label = { Text(suggestion) },
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Mensaje para Etter…") },
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(28.dp),
                    enabled = !busy,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                Spacer(modifier = Modifier.size(8.dp))
                FilledIconButton(
                    onClick = { send() },
                    enabled = !busy && input.isNotBlank(),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Enviar")
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onDismiss = { showSettings = false },
            onSaved = {
                agent = null
                showSettings = false
            },
        )
    }
}

@Composable
private fun MessageRow(bubble: ChatBubble) {
    if (bubble.fromUser) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .background(
                        brush = UserBubbleBrush,
                        shape = RoundedCornerShape(24.dp, 24.dp, 8.dp, 24.dp),
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF160A26),
                )
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp, 24.dp, 24.dp, 8.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = bubble.text,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun statusLabel(state: AvatarState): String = when (state) {
    AvatarState.Idle -> "IA local · en línea"
    AvatarState.Listening -> "Escuchando…"
    AvatarState.Thinking -> "Pensando…"
    AvatarState.Working -> "Trabajando…"
    AvatarState.Success -> "Listo"
    AvatarState.Error -> "Algo salió mal"
    AvatarState.Sleeping -> "En reposo"
    AvatarState.Waking -> "De vuelta"
    AvatarState.Celebrating -> "¡Lo conseguí!"
    AvatarState.Confused -> "No te entendí"
}

@Composable
private fun SettingsDialog(
    settings: SettingsStore,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    var mcpUrl by remember { mutableStateOf(settings.mcpUrl) }
    var mcpToken by remember { mutableStateOf(settings.mcpToken) }
    var modelUrl by remember { mutableStateOf(settings.modelUrl) }
    var modelName by remember { mutableStateOf(settings.modelName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Conexiones locales") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = mcpUrl,
                    onValueChange = { mcpUrl = it },
                    label = { Text("Servidor MCP Streamable HTTP (opcional)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = mcpToken,
                    onValueChange = { mcpToken = it },
                    label = { Text("Token MCP (opcional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = modelUrl,
                    onValueChange = { modelUrl = it },
                    label = { Text("Ollama URL") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Modelo Qwen local") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    settings.mcpUrl = mcpUrl
                    settings.mcpToken = mcpToken
                    settings.modelUrl = modelUrl
                    settings.modelName = modelName
                    onSaved()
                },
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
