package tech.essentialsoftware.etter.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import tech.essentialsoftware.etter.agent.LocalAgent
import tech.essentialsoftware.etter.avatar.AnimatedAvatar
import tech.essentialsoftware.etter.avatar.AvatarState
import tech.essentialsoftware.etter.data.SettingsStore

private data class ChatBubble(
    val text: String,
    val fromUser: Boolean,
)

@Composable
fun EtterApp(settings: SettingsStore) {
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(ChatBubble("Hola. Puedo ayudarte con tareas locales mediante MCP.", fromUser = false)),
        )
    }
    var avatarState by remember { mutableStateOf(AvatarState.Idle) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("IA local y MCP listos para configurar") }
    var showSettings by remember { mutableStateOf(false) }
    var agent by remember { mutableStateOf<LocalAgent?>(null) }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        messages = messages + ChatBubble(text, fromUser = true)
        input = ""
        busy = true
        avatarState = AvatarState.Thinking
        status = "El modelo local está trabajando…"
        scope.launch {
            try {
                val answer = withContext(Dispatchers.IO) {
                    val localAgent = agent ?: LocalAgent(settings).also { agent = it }
                    localAgent.chat(text)
                }
                messages = messages + ChatBubble(answer, fromUser = false)
                avatarState = AvatarState.Success
                status = "Respuesta local completada"
                scope.launch {
                    delay(1_200)
                    avatarState = AvatarState.Idle
                }
            } catch (error: Exception) {
                messages = messages + ChatBubble(error.message ?: "Error local", fromUser = false)
                avatarState = AvatarState.Error
                status = "No se pudo completar la tarea"
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedAvatar(
                state = avatarState,
                modifier = Modifier.size(112.dp),
            )
            Spacer(modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Etter local", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { showSettings = true }) {
                Text("Ajustes")
            }
        }

        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Matrix", "Correo", "Teléfono", "Navegador").forEach { capability ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = capability,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages) { bubble ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (bubble.fromUser) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 560.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (bubble.fromUser) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (bubble.fromUser) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Text(
                            text = bubble.text,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Mensaje para Etter") },
            placeholder = { Text("Escribe una tarea…") },
            minLines = 2,
            maxLines = 4,
            enabled = !busy,
        )
        Button(
            onClick = ::send,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !busy && input.isNotBlank(),
        ) {
            Text("Enviar")
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onDismiss = { showSettings = false },
            onSaved = {
                agent = null
                showSettings = false
                status = "Ajustes guardados cifradamente"
            },
        )
    }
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
                    label = { Text("Servidor MCP Streamable HTTP") },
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
