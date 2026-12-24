# Instalables

El workflow `.github/workflows/installers.yml` genera artifacts sin publicar releases:

- Android: APK de instalación `debug`, firmado con la clave de depuración de Android.
- Linux: paquete DEB y tarball para x86_64.
- macOS: paquete PKG que instala `Etter.app` en `/Applications`.
- Windows: instalador Inno Setup para x64.

Los binarios de CI no están firmados con certificados de producción ni notarizados. Para distribuirlos externamente hace falta configurar firma y notarización con las credenciales del proyecto.

El modelo predeterminado en ambos clientes es `qwen2.5:1.5b`, ejecutado por Ollama en loopback. Para dispositivos más limitados se puede seleccionar `qwen2.5:0.5b` en la configuración o en Ajustes de Android.
