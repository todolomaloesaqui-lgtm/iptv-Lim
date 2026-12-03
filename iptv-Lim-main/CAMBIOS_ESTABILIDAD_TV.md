# Cambios de estabilidad y Android TV

## Aplicados
- `Playback.collapse()` deja de iniciar la animación que montaba una segunda `PlayerView` mientras se desmontaba la pantalla expandida. Esto evita el cambio simultáneo de superficies que podía causar el parpadeo/rebote; el objeto ExoPlayer se conserva y la miniatura aparece sin reiniciar la reproducción.
- La minimización desde fullscreen verifica que el estado siga activo antes de cerrar la vista tras la transición.
- La aplicación permite orientación por sensor en navegación normal y prioriza horizontal al entrar en fullscreen.
- La lista de canales incluye foco Compose para navegación con DPAD.
- Inicio incorpora una fila compacta de canales en vivo con el programa EPG disponible y reduce el encabezado.
- Los controles fullscreen limitan su ancho máximo para mantener una distribución más compacta en pantallas grandes.
- Se eliminó la firma con contraseña fija y el keystore incluido del proyecto. El workflow genera APK debug sin firma privada; no se debe publicar ese APK como actualización firmada de una instalación anterior.

## Verificación pendiente
Este entorno no tiene Gradle/Android SDK configurado, por lo que la compilación debe validarse en GitHub Actions. Si falla, revisar el log del job y corregir antes de instalar.
