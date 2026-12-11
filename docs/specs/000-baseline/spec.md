# 000 — Baseline: comportamiento actual de Iskay Commander

- **Estado:** Implementada (referencia viva)
- **Versión:** 0.1.0 + cambios sin publicar (renombrado a Iskay Commander, [ADR-0004](../../decisions/0004-renombrar-a-iskay-commander.md))
- **Fecha:** 2026-12-11

Este documento describe **lo que Iskay Commander hace hoy**. Es la referencia contra la que se
comparan las specs nuevas: cada spec debe indicar qué requisitos de aquí agrega, modifica o
elimina. Cuando una spec se implementa, este documento se actualiza.

**Verificación:**
- `JUnit` indica una prueba automática (clase#método).
- `Manual` indica un paso de la [lista de verificación manual](#9-lista-de-verificación-manual).

---

## 1. Ventana y paneles

**REQ-PAN-01 — Dos paneles iguales.** La ventana, con el título "Iskay Commander", muestra un `SplitPane` horizontal con dos
paneles de archivos al 50 % y, debajo, la barra de teclas de función.
- CA: al abrir, el divisor está al centro y ambos paneles tienen el mismo ancho. *(Manual M1)*

**REQ-PAN-02 — Partes de cada panel.** De arriba abajo:
- Un selector de unidad (`File.listRoots()`) y un campo de ruta.
- Una tabla con las columnas Nombre, Ext, Tamaño y Fecha.
- Una línea de estado.
- CA: el selector lista todas las unidades. Si se abre la lista después de conectar un USB, la unidad nueva aparece. *(Manual M2)*

**REQ-PAN-03 — Formato de filas.**
- Las carpetas se muestran como `[nombre]`, en negrita, con Ext vacía y Tamaño `<DIR>`.
- Los archivos muestran el nombre sin extensión, la extensión aparte (sin el punto) y el tamaño en bytes con separador de miles.
- La fecha se muestra como `dd/MM/yyyy HH:mm`.
- Un nombre que empieza con punto (`.gitignore`) no tiene extensión.
- CA: `informe.final.pdf` se muestra como Nombre `informe.final` y Ext `pdf`. *(JUnit `ModelTest#splitsNameAndExtension`)*

**REQ-PAN-04 — Fila `..`.** Si la carpeta tiene padre, la primera fila es `[..]`. En la raíz de una unidad no aparece.
- CA: listar una carpeta con padre devuelve `..` en primer lugar. *(JUnit `ModelTest#listsParentLinkFirstThenEverything`)*

**REQ-PAN-05 — Orden.** Siempre va primero `..`, luego las carpetas y luego los archivos. Dentro de cada grupo, el orden lo da la columna elegida con clic en su encabezado (asc/desc); por defecto es el nombre sin distinguir mayúsculas. Al cambiar el orden, el cursor sigue sobre el mismo archivo.
- CA: con orden descendente por nombre, `..` y las carpetas siguen arriba. *(JUnit `ModelTest#orderingKeepsParentAndFoldersOnTopEvenWhenReversed`, Manual M3)*

**REQ-PAN-06 — Línea de estado.** El texto es `X archivos, Y carpetas, Z KB seleccionados   (de N archivos, M carpetas)`.
- X e Y cuentan los elementos marcados. Z es la suma de los tamaños de los archivos marcados, en KB redondeados hacia arriba. N y M son los totales de la carpeta, sin contar `..`.
- CA: al marcar una carpeta y un archivo de 9 bytes se lee `1 archivos, 1 carpetas, 1 KB seleccionados`. *(Manual M4)*

**REQ-PAN-07 — Panel activo.** Siempre hay exactamente un panel activo, marcado con la pseudo-clase CSS `:active-panel`: borde cian, campo de ruta resaltado y cursor como barra sólida. El panel inactivo muestra el cursor solo como un contorno. El panel activo es el que contiene el foco del teclado, y esto se cumple aunque la ventana esté en segundo plano. Al arrancar, el activo es el izquierdo.
- CA: tras arrancar, el panel izquierdo tiene el borde cian. Tras pulsar Tab, lo tiene el derecho. *(Manual M5)*

**REQ-PAN-08 — Campo de ruta.**
- Enter navega a la ruta escrita (las comillas se ignoran).
- Si la ruta es un archivo, navega a su carpeta y pone el cursor sobre él.
- Si la ruta no existe, muestra un error y restaura la ruta anterior.
- Esc restaura la ruta y devuelve el foco a la tabla.
- CA: escribir `C:\Windows\notepad.exe` y pulsar Enter deja el cursor sobre `notepad` en `C:\Windows`. *(Manual M6)*

**REQ-PAN-09 — Selector de unidad.** Elegir una unidad navega a su raíz. Si la unidad no está lista, muestra un error y vuelve a la unidad anterior.
- *(Manual M2)*

**REQ-PAN-10 — Error al listar.** Si una carpeta no se puede abrir, por ejemplo por falta de permisos, se muestra el diálogo "No se puede abrir la carpeta" y el panel se queda donde estaba. La aplicación no se cierra.
- *(Manual M7)*

**REQ-PAN-11 — Estilo.** Todo el estilo está en `commander.css`:
- Fondo azul oscuro y texto claro.
- Archivos marcados en amarillo y negrita (pseudo-clase `:marked`).
- Carpetas en blanco y negrita (`:directory`).

## 2. Teclado y ratón

Los atajos se capturan con `addEventFilter`, así que funcionan aunque la tabla tenga el foco.

| ID | Entrada | Comportamiento | Verificación |
|----|---------|----------------|--------------|
| REQ-KEY-01 | Tab / Shift+Tab | Cambia el panel activo y le da el foco | Manual M5 |
| REQ-KEY-02 | ↑ / ↓ (y RePág/AvPág/Inicio/Fin de la tabla) | Mueve el cursor | Manual M8 |
| REQ-KEY-03 | Enter o doble clic | Sobre `..`: sube. Sobre una carpeta: entra con el cursor en la primera fila. Sobre un archivo: lo abre con la aplicación asociada (`Desktop.open`, o `rundll32` si no hay soporte), fuera del hilo FX. Si falla, muestra "No se pudo abrir el archivo" | Manual M8 |
| REQ-KEY-04 | Backspace | Sube a la carpeta padre con el cursor en la carpeta de la que vino. En la raíz no hace nada | Manual M8 |
| REQ-KEY-05 | Insert / Espacio | Marca o desmarca la fila del cursor y lo baja una fila. `..` no se puede marcar, pero el cursor baja igual | Manual M4 |
| REQ-KEY-06 | Ctrl+R | Vuelve a leer la carpeta del panel activo y conserva el cursor y las marcas de los elementos que siguen existiendo | Manual M9 |
| REQ-KEY-07 | F3, F4, F5, F6, F7, F8 o Supr, F10 | Ejecutan la acción correspondiente (secciones 3 y 4). Con Ctrl, Alt o Shift no se interceptan (Alt+F4 sigue cerrando la ventana) | Manual |
| REQ-KEY-08 | Botones de la barra inferior | Hacen lo mismo que su tecla y no le quitan el foco al panel | Manual M10 |

## 3. Abrir, ver y editar

**REQ-EXT-01 — F3 Ver.** Abre el archivo del cursor con el programa visor, que por defecto es
`notepad.exe` (clave `viewer` del `.properties`). El programa se lanza con
`ProcessBuilder(programa, rutaArchivo)`. Sobre una carpeta o sobre `..` no hace nada.

**REQ-EXT-02 — F4 Editar.** Funciona igual que F3, pero con el programa editor (clave `editor`, por defecto `notepad.exe`).
- CA: F4 sobre `a.txt` lanza `notepad.exe <ruta>\a.txt`. *(Manual M11)*

**REQ-EXT-03 — Error al lanzar.** Si el programa no se puede iniciar, se muestra el diálogo "No se pudo abrir el editor (programa)" junto con la ruta y la causa.

## 4. Operaciones de archivos

Elementos afectados: los marcados del panel activo, en el orden en que se muestran. Si no hay
ninguno marcado, el elemento del cursor (salvo `..`). Si no hay ninguno, la tecla no hace nada.

**REQ-OP-01 — F5 Copiar.** Copia los elementos a la carpeta del panel opuesto, después de una confirmación que muestra el destino. Las carpetas se copian de forma recursiva y se conserva la fecha de modificación de los archivos.
- CA: *(JUnit `FileOperationsTest#copiesASingleFileKeepingTheSource`, `#copiesADirectoryRecursively`, `#copyKeepsTheModificationTime`)*

**REQ-OP-02 — F6 Mover.** Igual que copiar, pero mueve:
- **Misma unidad y destino inexistente:** un solo renombrado.
- **Misma unidad, archivo por archivo:** `Files.move`.
- **Entre unidades:** copia y luego borra.
- Si el destino es una carpeta que ya existe, el contenido se fusiona. Los archivos omitidos se quedan en el origen junto con su carpeta.
- CA: *(JUnit `#movesAFile`, `#movesADirectoryTree`, `#moveMergesIntoAnExistingFolderAndKeepsSkippedFiles`, `#moveOverwritesWhenAsked`)*

**REQ-OP-03 — Conflictos.** Si el archivo de destino existe, se pregunta **Sobrescribir / Omitir / Sobrescribir todos / Cancelar**. El diálogo muestra la ruta, el tamaño y la fecha de ambos archivos.
- "Sobrescribir todos" aplica al resto de la operación.
- "Cancelar" detiene la operación; lo ya copiado se queda.
- Un destino de solo lectura se sobrescribe.
- Si el destino es una carpeta con el mismo nombre que un archivo (o al revés), es un error.
- CA: *(JUnit `#conflictSkipKeepsTheExistingTarget`, `#conflictOverwriteReplacesTheTarget`, `#overwriteAllAsksOnlyOnce`, `#conflictCancelStopsTheOperation`, `#overwritesAReadOnlyTarget`)*

**REQ-OP-04 — Validaciones.** Copiar o mover:
- **Con origen y destino en la misma carpeta:** error, sin confirmación previa.
- **Una carpeta dentro de sí misma, o un elemento sobre sí mismo:** error.
- CA: *(JUnit `#refusesToCopyAFolderIntoItself`, `#refusesToCopyOntoItself`)*

**REQ-OP-05 — F7 Nueva carpeta.** Pide un nombre (sin espacios al inicio ni al final) y crea la carpeta en el panel activo, con el cursor sobre ella. Son errores:
- un nombre vacío, `.` o `..`;
- caracteres `<>:"/\|?*` o de control;
- una carpeta que ya existe.
- CA: *(JUnit `#createsADirectory`, `#rejectsInvalidDirectoryNames`, `#rejectsAnExistingDirectory`)*

**REQ-OP-06 — F8 / Supr Borrar.** Pide confirmación mostrando hasta 10 nombres y "… y N más". Las carpetas se borran de forma recursiva. Los archivos de solo lectura se borran. Los enlaces simbólicos y las *junctions* se eliminan sin seguirlos. Las rutas que ya no existen se ignoran.
- CA: *(JUnit `#deletesFilesAndFoldersRecursively`, `#deletesReadOnlyFiles`, `#deleteIgnoresMissingPaths`)*

**REQ-OP-07 — Progreso y cancelación.** Copiar, mover y borrar se ejecutan en un `Task`, en un hilo aparte. Si la operación dura más de 300 ms, aparece un diálogo modal con el título, el archivo actual y una barra de progreso:
- en bytes para copiar y mover;
- en entradas para borrar.

El botón Cancelar, o cerrar el diálogo, detiene la operación entre bloques de 1 MB, y el archivo a medio copiar se borra. La UI nunca se congela.
- CA: *(JUnit `#cancellingStopsWithoutLeavingPartialFiles`, `#reportsProgressUpToTheTotal`, Manual M12)*

**REQ-OP-08 — Después de cada operación.** Se refrescan ambos paneles y se borran las marcas.
- Si el elemento del cursor desapareció, el cursor se queda en la misma posición.
- El foco vuelve al panel activo.

**REQ-OP-09 — Errores.** Los errores (permisos, archivo en uso, inexistente, etc.):
- detienen la operación;
- se muestran en un diálogo con un mensaje legible (`ErrorMessages`);
- no cierran la aplicación.

## 5. Persistencia

**REQ-PER-01 — Guardar al cerrar.** Al cerrar la aplicación (F10, Alt+F4 o el botón de cerrar), se escribe `%USERPROFILE%\.iskay.properties` con estas claves:
- `left.path` y `right.path`;
- `window.width`, `window.height`, `window.x` y `window.y` (tamaño de la ventana con bordes);
- `window.maximized`;
- `viewer` y `editor`.

Si la ventana está maximizada, se conservan el tamaño y la posición "normales" anteriores.

**REQ-PER-02 — Restaurar al abrir.**
- Las rutas y el tamaño se restauran (mínimo 600×400).
- La posición solo se restaura si cae en un monitor conectado.
- Si una ruta ya no existe, el panel abre el home del usuario.
- Un archivo inexistente o con valores inválidos da los valores por defecto (home, 1100×700 y `notepad.exe`) sin error.
- CA: *(JUnit `SettingsStoreTest#savesAndRestoresEverything`, `#missingFileGivesDefaults`, `#brokenValuesFallBackToDefaults`, Manual M13)*

**REQ-PER-03 — Argumentos.** `java -jar iskay-<versión>.jar [izq] [der]` abre esas carpetas en lugar de las guardadas.

**REQ-PER-04 — Migración del nombre anterior.** Al cargar, si no existe `.iskay.properties` pero sí
el archivo de configuración del nombre anterior (constante `AppConfig.LEGACY_SETTINGS_FILE`, ver
[ADR-0004](../../decisions/0004-renombrar-a-iskay-commander.md)), este se copia a `.iskay.properties`
y se usa. El archivo anterior no se modifica. Si `.iskay.properties` ya existe, no se migra nada.
- CA: *(JUnit `SettingsStoreTest#migratesTheLegacyFileOnFirstLoadAndKeepsIt`, `#doesNotMigrateWhenTheNewFileAlreadyExists`)*

## 6. Requisitos no funcionales

- **REQ-NF-01:** las clases de `model` y `ops` no dependen de JavaFX y se prueban con JUnit 5 y `@TempDir`.
- **REQ-NF-02:** la UI solo se modifica en el hilo de JavaFX.
- **REQ-NF-03:** `mvn package` genera un JAR ejecutable, cuya clase main es `Launcher` (no extiende `Application`), con `Enable-Native-Access: ALL-UNNAMED`.
- **REQ-NF-04:** `mvn javafx:run` ejecuta la aplicación.
- **REQ-NF-05:** solo se usan las dependencias JavaFX (`javafx-controls`) y JUnit 5.

## 7. Limitaciones conocidas (no son requisitos)

- El listado de carpetas es síncrono en el hilo FX.
- No hay un visor interno.
- No hay "Omitir todos" en los conflictos.
- No se pueden marcar varios archivos con Shift+flechas ni con un comodín (`+` / `-` de Total Commander).

## 8. Fuera de alcance actual

Compresión, FTP, búsqueda, comparación de carpetas, renombrado (Shift+F6), menú principal y temas.

## 9. Lista de verificación manual

Ejecuta `mvn javafx:run` con dos carpetas de prueba.

| # | Pasos | Resultado esperado |
|---|-------|--------------------|
| M1 | Abrir la app | Dos paneles iguales y la barra F3–F10 abajo |
| M2 | Abrir el selector de unidad y elegir otra | El panel navega a esa raíz |
| M3 | Clic en "Tamaño" dos veces | Orden asc/desc. `..` y las carpetas siguen arriba |
| M4 | ↓, Espacio, Insert | Dos elementos en amarillo, el cursor dos filas más abajo y el estado actualizado |
| M5 | Tab | El borde cian pasa al otro panel |
| M6 | Escribir una ruta de archivo y pulsar Enter | El panel va a su carpeta con el cursor sobre el archivo |
| M7 | Enter sobre una carpeta sin permiso (p. ej. `C:\System Volume Information`) | Diálogo de error. La app sigue abierta |
| M8 | Enter en una carpeta, Backspace, Enter sobre un `.txt` | Entra, vuelve con el cursor en la carpeta y abre el archivo |
| M9 | Crear un archivo desde fuera de la app y pulsar Ctrl+R | Aparece, y las marcas se conservan |
| M10 | Clic en "F7 Nueva carpeta" | Diálogo; el foco sigue en el panel |
| M11 | F4 sobre un `.txt` | Se abre en Notepad |
| M12 | F8 sobre una carpeta con 20 000 archivos | Diálogo de progreso con el archivo actual. Cancelar lo detiene |
| M13 | Cambiar de carpetas, F10 y volver a abrir | Se restauran las rutas y el tamaño |
