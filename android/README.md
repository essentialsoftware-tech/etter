# Etter Android

Proyecto Gradle con JDK 17, Android SDK 35 y Compose.

```bash
cd android
./gradlew assembleDebug
```

La app usa Material 3 con formas expresivas, avatar Canvas nativo, MCP Streamable HTTP y Ollama local. Las credenciales MCP se cifran con Android Keystore.

No se incluye acceso directo a contenidos sensibles del teléfono: esas capacidades se exponen mediante un servidor MCP instalado y autorizado en el dispositivo.
