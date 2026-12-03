LUMIO - reproductor pantalla completa + mini reproductor + boton de busqueda

- LumioPlayerControls.kt (nuevo): controles de pantalla completa (VOD y en vivo).
- MainActivity.kt: FullscreenView usa LumioFullscreenControls; MiniPlayer con zoom de dos dedos
  y botones circulares; boton de busqueda flotante sobre la barra de secciones (a la izquierda).
- Playback.kt: Playback.plot (sinopsis) y Nav.miniW (tamano del mini reproductor).
- app/build.gradle.kts: material-icons-extended.
No se compilo en el entorno de preparacion: el primer build en GitHub Actions es la prueba.

Segunda ronda:
- Reproductor en linea (ficha de pelicula/serie) con los mismos botones circulares.
- En pantalla completa con controles visibles, deslizar hacia abajo minimiza al mini reproductor con animacion de encogerse (y crece al volver).
- Se elimino la seccion Inicio de la navegacion (la app abre en TV en vivo).
