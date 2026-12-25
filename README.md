# Overcast AI Platform

Overcast como base, conservando el clima y añadiendo un asistente de IA multiplataforma.

## Componentes

- `app`: Android Kotlin + Jetpack Compose + Material 3 Expressive.
- `desktop`: escritorio Rust + Tauri 2 para Linux, Windows y macOS.
- Clima: providers, ubicaciones, widgets, alertas, radar, iconos y escenas de Overcast.
- IA híbrida: APIs comerciales y modelos locales.
- Integraciones: Matrix, email, notificaciones, salud, calendario, contactos, navegador y MCP.

## Proveedores de IA

La aplicación permite configurar en Ajustes:

- OpenAI, Anthropic, Google Gemini, OpenRouter, DeepSeek y Groq.
- Ollama, LM Studio y LocalAI para modelos locales.
- ML Kit GenAI en dispositivo cuando el hardware lo admite.

Las claves se guardan en `EncryptedSharedPreferences` mediante el repositorio de ajustes de Overcast. Los proveedores locales no requieren clave.

## MCP

`McpHttpClient` implementa cliente MCP Streamable HTTP con JSON-RPC 2.0:

- `initialize`.
- `tools/list` y `tools/call`.
- `resources/list` y `resources/read`.
- `prompts/list` y `prompts/get`.
- Respuestas JSON y eventos `text/event-stream`.
- Token bearer opcional.

Los módulos de Matrix, email, teléfono y navegador pueden exponerse como herramientas MCP. Las llamadas de voz Matrix requieren MatrixRTC o una pasarela equivalente; no se simulan.

## Desktop

```bash
cd desktop
cargo check
cargo run
```

El escritorio usa Tauri 2 y una interfaz local. No expongas el servidor en una red pública.

## Android

Requisitos: JDK 21, Android SDK 37.1 y el repo sibling `sameerasw/essentials` en `../essentials`, igual que en Overcast upstream.

```bash
git clone https://github.com/sameerasw/essentials.git ../essentials
./gradlew assembleGithubDebug
```

El APK de debug se genera en `app/build/outputs/apk/github/debug/`.

## Verificación

```bash
cargo fmt --all -- --check
cargo check --manifest-path desktop/Cargo.toml
./gradlew assembleGithubDebug
```

## Estado de las integraciones

La base de Overcast, el clima, los proveedores de IA y el cliente MCP HTTP están incluidos. Matrix, email, salud, calendario, contactos y control del navegador tienen contratos y servicios base; las implementaciones nativas completas dependen de los permisos del sistema, de servidores MCP o de MatrixRTC.

## License

MIT; consulta `LICENSE` y los créditos de Overcast.
