# Instalables y descargas

El workflow `.github/workflows/installers.yml` genera artifacts y un ZIP descargable llamado `etter-actions-bundle`.

- Android: APK de instalación `debug`, firmado con la clave de depuración de Android.
- Linux: paquete DEB y tarball para x86_64.
- macOS: paquete PKG que instala `Etter.app` en `/Applications`.
- Windows: instalador Inno Setup para x64.

## Descargar el resultado

En GitHub, abre **Actions → Installers → ejecución → Artifacts** y descarga `etter-actions-bundle`.

Desde la terminal:

```bash
gh run download <run_id> --repo essentialsoftware-tech/etter --name etter-actions-bundle --dir ./etter-actions
```

El ZIP se crea incluso si algún build falla. Contiene solamente los instaladores disponibles y un archivo `RESULTS.txt` con el estado de Android, Linux, macOS y Windows. No se crean releases.

Los binarios de CI no están firmados con certificados de producción ni notarizados. Para distribuirlos externamente hace falta configurar firma y notarización con las credenciales del proyecto.

El modelo predeterminado en ambos clientes es `qwen2.5:1.5b`, ejecutado por Ollama en loopback. Para dispositivos más limitados se puede seleccionar `qwen2.5:0.5b` en la configuración o en Ajustes de Android.
