# Seguridad y privacidad

- El escritorio escucha solo en `127.0.0.1`; no uses túneles, `0.0.0.0` ni reenvío público.
- La URL inicial lleva un token aleatorio en el fragmento. Las APIs lo exigen mediante `X-Etter-Token` y no configuran CORS.
- El desktop sirve CSP, `no-store` y `X-Content-Type-Options`.
- Android usa Android Keystore mediante `EncryptedSharedPreferences` y no permite backups de la app.
- El cleartext HTTP está restringido a loopback. Usa HTTPS para MCP remoto.
- Ollama solo se conecta a `127.0.0.1` o `localhost` desde el núcleo Rust.
- Los datos de salud, contactos, calendario, correo y navegador son sensibles: el servidor MCP debe mostrar permisos y registro de acciones.
- No pegues tokens en issues, PRs ni registros. Usa variables de entorno o el almacenamiento cifrado de la app.

Esta base no es una puerta trasera para acceder a un teléfono o navegador ajeno. Cada acción requiere un servidor MCP autorizado por su propietario.
