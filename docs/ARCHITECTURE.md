# Arquitectura

## Flujo

1. El usuario escribe en Android o en el escritorio.
2. Android habla con un servidor MCP Streamable HTTP; el escritorio inicia servidores MCP por `stdio`.
3. El núcleo pide `initialize`, `notifications/initialized` y `tools/list` según el protocolo MCP `2025-03-26`.
4. El modelo local Ollama recibe el historial y las herramientas. Si solicita una tool call, Etter ejecuta `tools/call` y envía el resultado de vuelta al modelo.
5. El modelo responde sin salir de la máquina local.

## Diseño para dispositivos modestos

- Modelo local Qwen configurable, con `qwen2.5:1.5b` como valor inicial y `qwen2.5:0.5b` para dispositivos más limitados. Android y escritorio rechazan URLs remotas y modelos de otras familias.
- Desktop sin un runtime UI pesado: un pequeño servidor Rust y recursos embebidos.
- Avatar Android dibujado con Compose Canvas a un máximo de aproximadamente 30 FPS.
- El avatar web se pausa fuera de pantalla y muestra una cara fija con `prefers-reduced-motion`.
- Android respeta `ANIMATOR_DURATION_SCALE` y no mantiene red en el hilo principal.
- El historial se mantiene en memoria; no hay base de datos ni telemetría.

## Fronteras

El núcleo Rust no implementa protocolos de Matrix, correo, telefonía o navegador. Esos protocolos pertenecen a servidores MCP independientes. Esto permite usar el mismo agente con implementaciones locales y evita mezclar credenciales de la app con credenciales de cada servicio.
