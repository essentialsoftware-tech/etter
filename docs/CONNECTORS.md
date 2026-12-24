# Conectores MCP

Etter es un cliente MCP. Cada integración es un servidor MCP que tú instalas y autorizas. El servidor guarda la cuenta Matrix o de correo y solicita los permisos del teléfono; Etter solo ve las herramientas publicadas.

## Escritorio

Añade servidores a `~/.config/etter/mcp.json`:

```json
{
  "model_url": "http://127.0.0.1:11434",
  "model": "qwen2.5:1.5b",
  "servers": [
    {
      "name": "matrix",
      "command": "/ruta/al/servidor-mcp-matrix",
      "args": ["--account", "@tu_usuario:example.org"],
      "enabled": true
    }
  ]
}
```

El comando se ejecuta directamente, sin shell. Reemplaza la ruta y los argumentos por los de tu servidor. Repite la entrada para correo, teléfono o navegador.

## Android

Configura la URL de un servidor MCP Streamable HTTP en Ajustes. El cliente admite:

- JSON-RPC 2.0.
- `Mcp-Session-Id`.
- Respuestas `application/json` y eventos `text/event-stream`.
- Authorization bearer opcional.

## Contratos útiles

| Integración | Herramientas que puede publicar el servidor |
| --- | --- |
| Matrix | `matrix_list_rooms`, `matrix_send_message`, `matrix_rtc_invite` |
| Correo | `email_list_messages`, `email_send` |
| Teléfono | `phone_list_notifications`, `phone_calendar_events`, `phone_contacts`, `phone_health_metrics` |
| Navegador | `browser_open`, `browser_click`, `browser_type`, `browser_screenshot` |

Los nombres son un contrato recomendado, no paquetes incluidos. Un servidor puede publicar otros nombres; el modelo descubre los schemas con `tools/list`.

## Llamadas Matrix

Un mensaje Matrix no es una llamada. Para llamadas de voz se necesita MatrixRTC o una pasarela equivalente ofrecida por el servidor MCP, además de permisos y una pantalla de llamada en la app. No simules una llamada si el servidor solo ofrece mensajería.

## Teléfono y navegador

El servidor del teléfono debe declarar permisos visibles para notificaciones, calendario, contactos y Health Connect. El servidor de navegador debe pedir confirmación antes de clicks, escritura, navegación o compartir datos. Etter no recibe datos del teléfono directamente y no abre puertos públicos.
