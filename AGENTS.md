# HardMusic

Guía de trabajo para este repositorio. Mantén aquí arquitectura, decisiones vigentes y verificaciones reproducibles. Registra los cambios publicados en GitHub Releases y los defectos reproducibles en incidencias.

## Proyecto

HardMusic es un reproductor Android de música local con editor de metadatos. La biblioteca y la reproducción funcionan sin conexión. Las búsquedas de datos y carátulas en iTunes son opcionales.

- Aplicación Kotlin de un módulo con Jetpack Compose, Material 3 y Navigation Compose. La actividad principal está configurada en vertical.
- Identificador y namespace `com.example.hardemusic`. Conserva el identificador para mantener la compatibilidad de las actualizaciones.
- Consulta `app/build.gradle.kts` para versión, SDK y variantes. La configuración actual declara minSdk 26 y compileSdk/targetSdk 35. Las dependencias están en `gradle/libs.versions.toml`.
- Código en `app/src/main/java/com/example/hardemusic/`, recursos en `app/src/main/res/` y pruebas locales en `app/src/test/`.

## Responsabilidades y comportamiento

### Interfaz y navegación

- `MainActivity` gestiona bienvenida, permisos, sesión multimedia y solicitudes de escritura y borrado. `Navigation.kt` define los destinos. `gui/MainLayout.kt` administra barras globales, selección y minirreproductor. Reutiliza las barras de detalle cuando corresponda.
- La biblioteca incluye canciones, álbumes, artistas, listas, calendario, historial y añadidos recientes. La búsqueda normaliza acentos, mayúsculas y puntuación. Mantén las claves de navegación independientes del idioma.
- `SongRow` comparte la selección de `MainViewModel`. Conserva su firma. La selección diaria del calendario y la selección múltiple son estados distintos. Editar, quitar de una lista y borrar del dispositivo tienen efectos diferentes.
- `MusicDesign`, `Look`, `PalettePicker` y `PlaybackArt` controlan temas, color dinámico, disposición del reproductor, portadas, fondos, progreso y animaciones. Respeta contraste, preferencias hápticas y orden de secciones y pestañas.
- Usa `AppText` para español e inglés, incluidos mensajes, accesibilidad, widget y notificación. Usa `notifyUser` y `NoticeHost` para avisos. Android controla sus diálogos de permisos.
- Reutiliza `CoverTile`. Distingue imagen pendiente de imagen ausente. Conserva el fotograma previo del reproductor hasta resolver la portada y reserva las iniciales para archivos sin imagen disponible.

### Reproducción

- `MainViewModel` coordina MediaPlayer, cola, progreso y foco de audio. `QueueOrder` decide orden y avance. `Sound` y `Transition` gestionan ecualizador, precarga y transición. Mantén como máximo un reproductor auxiliar.
- El fundido admite 0 a 12 segundos. Con fundido a cero, el encadenamiento depende del ajuste y de la compatibilidad del archivo. El temporizador puede pausar por tiempo o al terminar la pista. En este último caso cancela la precarga encadenada y evita el solapamiento.
- Una pulsación de Anterior reinicia la pista. Dos en hasta 1,2 segundos vuelven a la anterior cuando existe. Usa `PreviousButton` para todas las superficies. El botón Atrás del sistema pertenece a la navegación.
- Sincroniza reproductor, minirreproductor, sesión, `NotificationHelper`, `MusicService` y `MusicWidget`. La restauración recupera canción, posición y contexto disponibles. Comprueba pérdida de foco, desconexión de auriculares y cierre explícito.

### Biblioteca, datos y archivos

- MediaStore proporciona la biblioteca. Identifica cada canción por su URI y usa ContentResolver. Reserva `Song` para datos de la pista. Usa StateFlow para estado compartido y estado local de Compose para interacciones temporales.
- `PlaylistViewModel` conserva listas en JSON. Las preferencias guardan opciones, favoritos y posición. `ListeningStore` usa SQLite para tiempo, reproducciones y saltos. Mantén migraciones sin pérdida y compatibilidad con listas antiguas.
- `ListeningRules` define el umbral de reproducción. Los saltos cuentan al pulsar Siguiente durante la reproducción. `Summary` e `Insights` generan estadísticas, resúmenes y tarjetas. Los géneros dependen de las etiquetas disponibles. Las listas inteligentes se calculan a partir de la biblioteca y la actividad local.
- El editor individual y múltiple admite MP3 y variantes compatibles de M4A AAC/ALAC. `Mp3Editor` coordina la escritura y `M4aTags` valida la estructura M4A y modifica las etiquetas. Conserva los campos no seleccionados, el audio, la extensión y el acceso a carátulas. La verificación estructural no garantiza que el sonido carezca de defectos.
- Conserva la vista previa, los patrones de nombre, la copia opcional y la recuperación ante errores. Coordina la escritura con la reproducción y la precarga. Valida el temporal antes de modificar el original y recupera la posición si se edita la pista activa.
- Mantén el tratamiento de permisos por versión de Android. Usa archivos de prueba para edición y borrado. Maneja cancelaciones, falta de red y errores de proveedores.

## Cómo trabajar

1. Revisa el estado de Git, la función y sus consumidores antes de cambiarla. Respeta el trabajo local del usuario.
2. Extiende el componente responsable con cambios acotados. Evita duplicar estado, lógica, dependencias y barras de navegación.
3. Ejecuta archivos, red y consultas fuera del hilo principal. Cancela trabajos obsoletos, limita cachés y evita consultar el progreso en pausa.
4. Prueba la ruta modificada y añade pruebas de regresión cuando sea posible. Informa qué se verificó y qué sigue pendiente de dispositivo.

## Validación y publicación

Desde PowerShell en la raíz, con el SDK de Android y JDK 17 disponibles:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

- Las pruebas locales cubren cola, controles, permisos, apariencia, búsqueda, temporizador, estadísticas y edición de MP3/M4A. Comprueba en dispositivo los cambios de audio, almacenamiento, notificaciones y Compose.
- Antes de una publicación, prueba instalación limpia y actualización desde la versión pública previa. Verifica biblioteca y permisos, español e inglés, carátulas, reproducción con pantalla bloqueada, controles externos, edición sobre copias, persistencia y migración del historial.
- Aumenta `versionCode`, ajusta `versionName` y genera un APK release firmado con la clave de distribución existente. Publica el APK como adjunto de GitHub Releases desde el commit probado. Conserva el nombre `app-release.apk` para el enlace de descarga.
- Mantén fuera del repositorio claves, contraseñas, configuración local, compilaciones y parches de trabajo. Incluye los scripts y archivos del Gradle Wrapper. Usa mensajes de commit en inglés, con prefijo semántico y verbo en imperativo.
