# Etter Android

Proyecto Gradle con JDK 17, Android SDK 35 y Compose.

```bash
cd android
./gradlew assembleDebug
```

La app usa Material 3 con formas expresivas, avatar Canvas nativo, MCP Streamable HTTP y Ollama local. El modelo predeterminado es Qwen `qwen2.5:1.5b`; también admite variantes Qwen como `qwen2.5:0.5b`. Las URLs de modelo remotas y las familias no Qwen se rechazan. Las credenciales MCP se cifran con Android Keystore.

No se incluye acceso directo a contenidos sensibles del teléfono: esas capacidades se exponen mediante un servidor MCP instalado y autorizado en el dispositivo.
