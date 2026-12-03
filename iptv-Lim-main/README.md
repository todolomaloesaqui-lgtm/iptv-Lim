# Lumio IPTV

App de Android (Kotlin, Jetpack Compose, Media3) para listas **Xtream** y **M3U**.

## Compilar
Cada `push` a `main` lanza el flujo **Build APK** (GitHub Actions). El APK queda en el artefacto `iptv-apk`.
GitHub Actions construye un APK debug para pruebas. Para actualizar una instalación existente debe configurarse la misma clave de firma privada mediante secretos de GitHub; un APK debug nuevo puede requerir desinstalar la versión anterior.
El número de versión interno (`versionCode`) sube solo con cada compilación.

## Funciones
- TV en vivo con tarjetas, guía de programación (corta del servidor y completa XMLTV), favoritos, multiview y búsqueda.
- Películas y series con filas por categoría, "Ver más" en cuadrícula, detalle con episodios y carátulas buscadas en línea si faltan.
- Reproductor en pantalla completa con controles propios (info, descargar, PiP, brillo, volumen, bloqueo, timeshift), mini reproductor redimensionable y reproducción en segundo plano.
- Descargas sin conexión, siguiente episodio descargable, caché en disco y actualización automática de la lista.
- Ajustes: búfer, audio y subtítulos, formato de pantalla, descargas solo con Wi-Fi, actualización de la lista.

## Notas
- Esta ronda: limpieza de archivos sin uso, carátulas en línea (TVmaze / iTunes), guía XMLTV para Xtream y M3U, y mensajes de error con botón Reintentar.
- Aún no hay pruebas automáticas. El primer build en Actions es la verificación.
- No subir keystores ni contraseñas al repositorio. La clave de firma de versiones publicadas debe guardarse como secreto fuera del código.
