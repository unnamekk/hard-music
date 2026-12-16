
<p align="center">
  <img src="./Banner%20-%20HardMusic.jpg" alt="HardMusic" width="100%">
</p>

# HardMusic para Android

HardMusic es un reproductor de música local y editor de metadatos para Android. Permite escuchar las canciones guardadas en el dispositivo, organizar la biblioteca, corregir etiquetas y carátulas, y consultar estadísticas de escucha desde una misma aplicación.

La reproducción, la gestión de listas y la edición local funcionan **sin conexión y sin crear una cuenta**. Las búsquedas de carátulas y metadatos en línea son opcionales.

**Android 8.0 o superior** · **Español e inglés** · **Kotlin y Jetpack Compose**

[Descargar el último APK](https://github.com/unnamekk/hard-music/releases/latest/download/app-release.apk) · [Ver versiones y novedades](https://github.com/unnamekk/hard-music/releases) · [Reportar un problema](https://github.com/unnamekk/hard-music/issues)

<p align="center">
  <img src="./Screenshots%20-%20HardMusic.jpg" alt="Vistas de la biblioteca y el reproductor de HardMusic" width="100%">
</p>

## Instalación

1. Descarga `app-release.apk` desde la [última versión publicada](https://github.com/unnamekk/hard-music/releases/latest).
2. Abre el APK en el dispositivo. Si Android lo solicita, autoriza la instalación desde la aplicación que abrió el archivo.
3. Inicia HardMusic y permite el acceso a la música del dispositivo para cargar la biblioteca.
4. En Android 13 o posterior, puedes conceder también el permiso de notificaciones.

Para actualizar, instala el nuevo APK sobre la versión anterior. Ambas versiones deben tener firmas compatibles. Desinstalar la aplicación puede borrar tus listas, favoritos, preferencias y estadísticas locales.

## Reproducción y sonido

Escucha música en segundo plano y controla la reproducción desde la pantalla principal, el reproductor completo, la notificación multimedia, la pantalla de bloqueo o el widget de Android.

| Función | Comportamiento |
|---|---|
| Cola de reproducción | Consulta las pistas pendientes, elige una canción de la cola o añade otra para que suene a continuación. |
| Modos de reproducción | Reproduce en orden, activa el modo aleatorio o repite una pista o la cola. |
| Botón Anterior | Una pulsación reinicia la canción. Dos pulsaciones en un máximo de 1,2 segundos vuelven a la pista anterior si está disponible. |
| Minirreproductor | Controla la música y arrastra la barra de progreso sin salir de la biblioteca. |
| Reanudación | Recupera la última canción, la posición guardada y el contexto de reproducción disponible al abrir la aplicación. |
| Fundido entre canciones (*crossfade*) | Superpone progresivamente el final de una pista y el inicio de la siguiente durante un intervalo configurable de 0 a 12 segundos. |
| Reproducción sin pausas (*gapless*) | Encadena pistas compatibles cuando el fundido está en cero y la opción está activada. |
| Ecualizador | Incluye perfiles Rock, Metal, Pop, Jazz, Rap y Trap, además de ajustes manuales por banda. |
| Temporizador de apagado | Pausa la música después de 1 a 180 minutos o al finalizar la canción actual. |
| Información de audio | Muestra el formato y la tasa de bits. El símbolo ≈ identifica un valor estimado. |

Configura las transiciones y los perfiles en **Configuración → Sonido y ecualizador**. Para programar una pausa, toca el icono de luna del reproductor. Si eliges terminar la canción actual, HardMusic evita que la siguiente empiece durante el fundido.

Las bandas del ecualizador y la reproducción sin pausas dependen del dispositivo y de los archivos. Para añadir el widget, abre el selector de widgets de Android y busca **HardMusic**.

## Biblioteca y búsqueda

- Explora canciones, álbumes, artistas y listas de reproducción.
- Consulta el historial del día, las incorporaciones recientes y el calendario de canciones añadidas por fecha.
- Ordena las canciones por título, artista, duración, año, fecha de incorporación o número de reproducciones, en orden ascendente o descendente.
- Usa el índice alfabético para desplazarte por colecciones extensas.
- Excluye los audios de WhatsApp desde Configuración.
- Mantén pulsada una canción para iniciar la selección múltiple, editar varias pistas o solicitar su eliminación del dispositivo.

La búsqueda combina palabras del título, el artista y el álbum en cualquier orden. Ignora mayúsculas, tildes y signos de puntuación. Por ejemplo, `acdc` encuentra **AC/DC**, y tanto `linkin numb` como `numb linkin` encuentran **Numb** de **Linkin Park**.

## Favoritos y listas de reproducción

Marca una canción con el corazón para añadirla a **Listas → Favoritos**. Desde la misma pantalla puedes crear listas, cambiar sus nombres y portadas, o seleccionar varias para editarlas o eliminarlas en conjunto.

Las listas admiten una portada personalizada. Si no eliges una y hay cuatro carátulas distintas disponibles, HardMusic genera un mosaico automáticamente.

| Lista automática | Contenido |
|---|---|
| Favoritos | Canciones marcadas con el corazón. |
| Más escuchadas | Las 50 canciones con más reproducciones registradas. |
| Redescubre | Canciones que escuchaste antes y llevan al menos 30 días sin reproducirse. |
| Nuevas canciones | Las 30 incorporaciones más recientes a la biblioteca. |
| Nunca reproducidas | Pistas sin reproducciones registradas en HardMusic. |
| Este mes | Canciones incorporadas a la biblioteca durante el mes actual. |
| Artistas frecuentes | Selección de canciones de los artistas que más escuchas. |
| Mezcla diaria | Combinación de canciones habituales y otras pistas de la biblioteca que cambia cada día. |

**Quitar una canción de una lista o eliminar la lista conserva los archivos de audio.** La opción **Eliminar del dispositivo** borra los archivos seleccionados y requiere confirmación de Android. Esta operación está disponible desde Android 11.

## Editor de metadatos

HardMusic permite editar una canción o aplicar cambios comunes a varias pistas. En la edición múltiple puedes conservar los valores originales de los campos que no quieras modificar.

| Área | Opciones |
|---|---|
| Etiquetas | Título, artistas, álbum, artista del álbum, año y número de pista. |
| Carátulas | Leer la imagen integrada, elegir una imagen local, reutilizar la portada del álbum o buscar una en línea. |
| Ajuste de imagen | Consultar resolución y tamaño, recortar, ampliar y ajustar el encuadre. |
| Búsqueda de datos | Consultar iTunes y revisar los metadatos sugeridos antes de guardarlos. |
| Archivos | Revisar los cambios, renombrar con patrones y crear una copia de seguridad opcional antes de escribir. |
| Verificación | Examinar la estructura y la duración del audio e identificar incompatibilidades de edición. |

### Formatos compatibles

El editor admite **MP3** y variantes compatibles de **M4A con AAC o ALAC**, incluidas algunas estructuras fragmentadas. Las carátulas para M4A deben ser JPG o PNG. La edición conserva el audio comprimido sin volver a codificarlo.

La compatibilidad de reproducción puede ser más amplia que la de edición. Un archivo protegido o con una estructura de metadatos no admitida puede reproducirse aunque no sea posible modificarlo. **Verificar audio** comprueba la estructura del archivo, pero no detecta todos los defectos audibles.

### Renombrado y copias de seguridad

Puedes combinar `{track}`, `{artist}`, `{title}` y `{album}` para definir el nombre de archivo. Por ejemplo, el patrón `{track} - {artist} - {title}` genera nombres como `03 - Artista - Canción.mp3`.

Si activas la copia de seguridad en la vista previa, HardMusic guarda el original con extensión `.bak` en **Descargas/HardMusic**. Esta opción requiere Android 10 o posterior. Para recuperar el audio, conserva la copia y restaura la extensión original en un duplicado.

## Estadísticas personales

En **Configuración → Tus estadísticas** puedes consultar la actividad de hoy, la semana, el mes, el año o todo el historial. Los controles de navegación permiten revisar meses y años anteriores.

- Tiempo de escucha, reproducciones, mejor racha y día de mayor actividad.
- Calendario de actividad, distribución por horas y horario de escucha más frecuente.
- Clasificaciones de canciones, artistas, álbumes y géneros cuando la biblioteca incluye esas etiquetas.
- Canciones más saltadas y comparación con el mes anterior completo.
- Artistas y canciones que llevas 30 días sin escuchar, disponibles en la vista de todo el historial.
- Tarjetas de resumen en PNG para compartir desde Android.

Una reproducción cuenta al escuchar cinco segundos o la mitad de la pista si dura menos de diez segundos. Adelantar la canción no suma el tiempo omitido. Los saltos se registran al pulsar **Siguiente** durante la reproducción.

Las estadísticas reflejan la actividad registrada por HardMusic en el dispositivo. Las métricas incorporadas en versiones posteriores empiezan a contar desde su instalación.

## Personalización

| Elemento | Opciones |
|---|---|
| Apariencia | Temas HardMusic, AMOLED, Midnight, Ocean, Forest, Lavender, Sunset, Paper y Cherry. |
| Colores | Paletas, círculo cromático y valores HEX para fondo, texto y acento, con ajuste de contraste. |
| Colores dinámicos | Extrae tonos de la carátula actual y conserva el tema elegido cuando no hay imagen disponible. |
| Reproductor | Diseños clásico, minimalista, vinilo y carátula completa. Fondo desenfocado opcional. |
| Carátulas | Estilos cuadrado, redondeado, circular y vinilo. Las pistas sin portada reciben una imagen con su inicial. |
| Progreso | Barra tradicional, onda visual o línea minimalista. |
| Inicio | Muestra, oculta y reordena el perfil, los accesos rápidos, la reproducción aleatoria, las sugerencias, el historial, la cola y las listas. |
| Navegación | Elige las pestañas visibles y su orden. |
| Movimiento y respuesta | Configura transiciones entre pantallas, rotación del vinilo, ecualizador animado y respuesta háptica de los controles. |
| Perfil e idioma | Personaliza el nombre y la foto. Cambia entre español e inglés sin reiniciar la aplicación. |

## Datos y permisos

HardMusic usa la biblioteca multimedia de Android. Las listas, los favoritos, las preferencias y las estadísticas se guardan localmente. Las copias de seguridad del editor corresponden a los archivos de audio seleccionados.

- **Música y audio.** Permite encontrar y reproducir archivos locales. En versiones anteriores a Android 13, Android lo presenta como acceso al almacenamiento.
- **Notificaciones y reproducción en segundo plano.** Permiten mantener los controles multimedia disponibles mientras usas otras aplicaciones.
- **Edición y eliminación.** Android puede solicitar autorización adicional para modificar o eliminar archivos concretos.
- **Internet y estado de la red.** Se utilizan para consultar metadatos y descargar carátulas. Al buscar en línea se envían a iTunes los términos de búsqueda correspondientes, como el artista, el título o el álbum.

## Desarrollo

El proyecto utiliza Kotlin, Jetpack Compose, Material 3 y Navigation Compose. La reproducción se basa en MediaPlayer y MediaSession. MediaStore proporciona acceso a la biblioteca, Coil gestiona la carga de imágenes y la persistencia local utiliza SharedPreferences, JSON y SQLite.

### Requisitos de compilación

- Android Studio con JDK 17.
- Android SDK 35.
- Gradle Wrapper incluido en el repositorio.

### Compilar y ejecutar pruebas

Clona el repositorio y abre la carpeta del proyecto en Android Studio.

```bash
git clone https://github.com/unnamekk/hard-music.git
cd hard-music
```

En Windows, abre PowerShell en la raíz del proyecto y ejecuta el siguiente comando.

```powershell
.\gradlew.bat testDebugUnitTest
```

En Linux o macOS, usa el Gradle Wrapper.

```bash
sh ./gradlew testDebugUnitTest
```

El APK de desarrollo se genera en `app/build/outputs/apk/debug/app-debug.apk`. Para instalarlo directamente en un teléfono o emulador, selecciona el dispositivo en Android Studio y ejecuta el módulo `app`.

Consulta [AGENTS.md](./AGENTS.md) para conocer la arquitectura, las convenciones de desarrollo y las verificaciones recomendadas antes de publicar.

## Reportar problemas

Abre una [incidencia en GitHub](https://github.com/unnamekk/hard-music/issues) e incluye la versión de HardMusic, el modelo del dispositivo, la versión de Android, los pasos para reproducir el problema y el resultado esperado. Si el fallo afecta a una canción concreta, indica también su formato y si ocurre en otros reproductores.





