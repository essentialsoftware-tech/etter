# etter

A local AI agent for all your daily tasks.

Etter es una base de asistente personal que funciona con IA local y MCP estándar. No necesita una API de un proveedor en la nube: el modelo se conecta a Ollama en `127.0.0.1` y las integraciones se conectan mediante servidores MCP que tú configuras.

## Componentes

- `crates/etter_core`: agente Rust, cliente MCP por `stdio`, herramientas y cliente Ollama.
- `crates/etter_desktop`: escritorio Rust ligero. Sirve una interfaz local únicamente en `127.0.0.1`, con token de sesión y CSP.
- `android`: aplicación Android Kotlin/Jetpack Compose con Material 3, formas expresivas y avatar animado nativo.
- `desktop/assets/avatar.js`: motor R Avatars con estados `idle`, `listening`, `thinking`, `working`, `success`, `error`, `sleeping`, `waking`, `celebrating` y `confused`.

## Inicio rápido

1. Instala [Ollama](https://ollama.com/) y prepara un modelo pequeño, por ejemplo:

   ```bash
   ollama run qwen2.5:1.5b
   ```

   Para dispositivos con menos recursos puedes usar `qwen2.5:0.5b` y seleccionarlo en la configuración o en Ajustes de Android. Ambos clientes rechazan modelos no Qwen y URLs de Ollama remotas.

2. Copia la configuración base:

   ```bash
   mkdir -p ~/.config/etter
   cp examples/mcp.json ~/.config/etter/mcp.json
   ```

3. Ejecuta el escritorio:

   ```bash
   cargo run -p etter_desktop
   ```

   La URL se abre en el navegador del sistema. El servidor Rust solo escucha en loopback; no lo expongas en una red pública.

## Android

Abre la carpeta `android` en Android Studio o ejecuta `./gradlew assembleDebug` con JDK 17 y Android SDK 35. En Ajustes de la app indica:

- URL MCP Streamable HTTP, por ejemplo `http://127.0.0.1:8000/mcp`.
- Token bearer del servidor MCP, si lo usa.
- URL de Ollama y nombre del modelo local.

La app chatea con Ollama aunque no haya ningún servidor MCP disponible: si el servidor no responde, el chat sigue funcionando sin herramientas y se reintenta al crear un agente nuevo (por ejemplo, al guardar Ajustes).

Las credenciales se guardan con `EncryptedSharedPreferences`. El tráfico cleartext está limitado a `127.0.0.1` y `localhost`; las conexiones remotas deben usar HTTPS.

## Integraciones

Matrix, correo, teléfono y navegador se exponen como herramientas MCP. El agente no adivina ni simula acciones: llama a la herramienta configurada y devuelve su resultado al modelo. Consulta [docs/CONNECTORS.md](docs/CONNECTORS.md) para los contratos y [docs/SECURITY.md](docs/SECURITY.md) para permisos.

Las llamadas de voz Matrix necesitan un servidor MCP compatible con MatrixRTC y una interfaz de llamada nativa; esta base incluye el cliente de herramientas, pero no una implementación propia de MatrixRTC. El acceso a notificaciones, salud, calendario y contactos del teléfono requiere un servidor MCP instalado en ese teléfono y permisos explícitos del usuario.

## Instalables CI

El workflow [.github/workflows/installers.yml](.github/workflows/installers.yml) genera artifacts para Android, Linux, macOS y Windows al abrir PRs relacionados, al integrar en `main` o bajo demanda. Además crea un ZIP `etter-actions-bundle` con los archivos disponibles y `RESULTS.txt`. Para descargarlo:

```bash
gh run download <run_id> --repo essentialsoftware-tech/etter --name etter-actions-bundle --dir ./etter-actions
```

También puedes entrar en Actions → Installers → ejecución → Artifacts. Android produce un APK `debug` instalable; desktop produce DEB/tarball, PKG e Inno Setup. No se crean releases. Los binarios de CI no están firmados con certificados de producción. Consulta [packaging/README.md](packaging/README.md).

## Verificación

```bash
cargo test --workspace
cargo fmt --all -- --check
```

La compilación Android se verificó con JDK 17 y Android SDK 35 mediante `./gradlew assembleDebug`; el workflow la repite en CI.
