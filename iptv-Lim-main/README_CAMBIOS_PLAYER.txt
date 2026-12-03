PATCH IPTV - UI BORRADOR REPRODUCTOR FULLSCREEN

Incluye:
- FullscreenPlayerOverlay.kt: UI Compose de pantalla completa, barra superior, acciones, controles de canales y reproducción, volumen, progreso y botones de estado.
- No modifica archivos existentes ni conecta callbacks al estado real del reproductor.

IMPORTANTE:
Este APK fue inspeccionado, pero no se dispone del proyecto fuente completo (Gradle y archivos Kotlin originales). Por eso este patch agrega un componente nuevo aislado, no reemplaza ni integra FullscreenView existente.
La ruta incluida asume el proyecto Android en app/src/main/java/com/orlando/iptv/player/ui y el package com.orlando.iptv.player.ui. Si tu proyecto usa otra estructura/package, mueve el archivo a la ubicación correspondiente y cambia la declaración package.

Dependencias potenciales:
- Compose Material3
- Material Icons Extended (Icons.Default.* usados aquí pueden requerir material-icons-extended alineado con la versión Compose del proyecto).

Para integración real, conectar los callbacks con el player actual y revisar la disponibilidad de seek/timeshift antes de activar retroceso/avance.

Contenido que vale la pena adaptar como ideas de UX de la app de referencia iMPlayer, sin copiar su código:
1) controles overlay que se ocultan automáticamente tras inactividad y reaparecen al tocar;
2) título/nombre del canal y programa actual + siguiente (EPG);
3) audio y subtítulos seleccionables, distinguiendo AUTO y pistas disponibles;
4) selector de relación de aspecto (original, ajustar, llenar, zoom);
5) botón de canales que abre lista lateral sin salir del video;
6) indicador LIVE y acción Ir al directo, habilitada solo si hay timeshift;
7) mostrar resolución/FPS solo si los datos reales están disponibles;
8) estado de favoritos, información del canal y controles bloqueables;
9) evitar que el video se reinicie al entrar/salir de fullscreen;
10) manejo de errores de stream, buffering y reconexión visible.
