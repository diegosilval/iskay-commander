# 002 — Enter: abrir o ejecutar según el tipo de archivo

- **Estado:** Aprobada
- **Autor:** —
- **Fecha:** 2026-12-11
- **Aprobada por / fecha:** el usuario, 2026-12-11 (ver la sección Decisiones)

## Problema

La baseline (REQ-KEY-03) dice que Enter sobre un archivo "lo abre con la aplicación asociada
(`Desktop.open`)". En la práctica eso **no sirve para programas ni scripts**, y cuando un archivo
no tiene aplicación asociada el resultado depende de Windows, no de Iskay Commander.

### Situación actual verificada (2026-12-11)

Método: inspección del código y una prueba con la misma llamada `java.awt.Desktop.open(File)`
(JDK 25.0.5 Temurin, Windows 11), lanzada desde un directorio de trabajo distinto al del archivo.

**Ruta en el código:**
1. `FilePanel.openCurrent` (Enter o doble clic) llama a `CommanderActions.openFile`.
2. `openFile` usa el hilo `launcher` y llama a `ExternalTools.openWithAssociatedApp`.
3. Esta usa `Desktop.open`, y `rundll32 url.dll,FileProtocolHandler` solo si `Desktop` no está disponible.

| Tipo | Resultado hoy | ¿Cumple lo pedido? |
|------|---------------|--------------------|
| `.exe`, `.com` | `IOException: … Error message: Unsupported URI content`. El JDK se niega a abrir ejecutables con `Desktop.open`. El usuario ve "No se pudo abrir el archivo". **No se ejecuta.** | No |
| `.bat`, `.cmd` | El mismo error, "Unsupported URI content". **No se ejecuta.** | No |
| `.ps1` | Se abre en el **Bloc de notas**; el script no se ejecuta (comprobado: no generó su archivo de salida). | Es el comportamiento estándar de Windows |
| Otros con asociación (`.txt`, `.xlsx`, `.pdf`…) | Se abren con su aplicación (comprobado con `.txt` → Notepad). El directorio de trabajo no está definido (lo decide Windows). | Sí |
| `.zip` | Se abre con la asociación de Windows (`CompressedFolder`, es decir, el Explorador). La spec 003 lo cambia. | — |
| Sin aplicación asociada (p. ej. `.zzqx9`, o `.jar` en este equipo) | `Desktop.open` devuelve **éxito**, y Windows abre su propio selector "¿Cómo quieres abrir este archivo?" (`OpenWith.exe`). La app no muestra ningún mensaje. | Parcial: no hay un mensaje claro |
| Cualquier tipo | El lanzamiento ocurre fuera del hilo FX, así que la UI no se congela, y los errores van a un diálogo. | Sí |

## Requisitos

La extensión se compara sin distinguir mayúsculas. Enter y el doble clic se comportan igual:
hacen la **acción propia de Iskay Commander** (ejecutar, preguntar o, con la spec 003, entrar al
comprimido). **Shift+Enter** siempre usa la asociación de Windows (REQ-002-09).
Las carpetas y `..` no cambian (REQ-KEY-03).

- **REQ-002-01 — Programas (`.exe`, `.com`).** Enter ejecuta el programa como lo haría un doble
  clic en el Explorador de Windows:
  - el directorio de trabajo es **la carpeta del programa**;
  - las aplicaciones de consola se abren en su **propia ventana de consola visible**;
  - las aplicaciones gráficas abren su ventana normalmente.
- **REQ-002-02 — Scripts por lotes (`.bat`, `.cmd`).** Enter los ejecuta en una **ventana de consola
  nueva**, con **su carpeta** como directorio de trabajo. Al terminar el script, la consola se cierra
  o queda abierta según la clave `batch.keepConsoleOpen` (REQ-002-11).
- **REQ-002-03 — Scripts de PowerShell (`.ps1`).** Lo que hace Enter depende de la clave
  `ps1.action` (REQ-002-10). Con el valor por defecto, `ask`, aparece el diálogo
  **"¿Qué hacer con «script.ps1»?"** con estas opciones:
  - **Ejecutar**: lanza `powershell.exe -NoExit -File "<script>"` en una **consola nueva**, con la carpeta del script como directorio de trabajo.
  - **Editar**: abre el script con el editor de F4.
  - **Cancelar**: no hace nada.
- **REQ-002-04a — Política de ejecución.** Al ejecutar un `.ps1`, se **respeta la política de
  ejecución (ExecutionPolicy) del equipo**:
  - el comando **no** incluye `-ExecutionPolicy Bypass` ni ningún otro argumento `-ExecutionPolicy`;
  - la app no modifica la política.

  Si la política bloquea el script, **el error se muestra**: el mensaje de PowerShell queda visible
  en la consola, que sigue abierta gracias a `-NoExit`. La app no lo oculta ni intenta otra forma de ejecutarlo.
- **REQ-002-04 — Otros archivos.** Enter los abre con la aplicación que Windows tiene asociada a
  su extensión (p. ej. `.xlsx` → Excel, `.pdf` → el lector de PDF). Esto es lo que se hace hoy.
- **REQ-002-05 — Sin aplicación asociada.** Si no hay una aplicación asociada, la app muestra su
  propio diálogo: "No hay ninguna aplicación asociada a los archivos .xyz", con estas opciones:
  - **Abrir con…**: abre el diálogo "Abrir con" de Windows para ese archivo.
  - **Cancelar**.
- **REQ-002-06 — Elevación y avisos de seguridad.** Ejecutar desde Iskay Commander no debe saltarse
  los controles de Windows:
  - un programa que requiere administrador muestra el aviso de UAC;
  - un archivo descargado de Internet muestra la misma advertencia de seguridad o de SmartScreen que en el Explorador.
- **REQ-002-07 — Sin congelar la UI.** Clasificar, comprobar la asociación y lanzar se hace fuera
  del hilo de JavaFX. El cursor y el teclado siguen respondiendo mientras tanto.
- **REQ-002-08 — Errores.** Si el programa no puede iniciarse (archivo dañado, "no es una
  aplicación Win32 válida", permiso denegado, archivo eliminado entre listar y pulsar Enter),
  se muestra un diálogo con un mensaje legible y la app sigue funcionando.
  - Si Windows ya mostró su propio mensaje (p. ej. el usuario canceló el UAC), la app no muestra uno duplicado.
- **REQ-002-09 — Shift+Enter: abrir con Windows.** Sobre cualquier archivo, Shift+Enter hace lo
  mismo que un doble clic en el Explorador de Windows (la acción predeterminada de su asociación),
  sin la lógica propia de Iskay:
  - un `.exe` o `.bat` se ejecuta;
  - un `.ps1` se abre en el Bloc de notas;
  - un `.zip` se abre en el Explorador.

  Si no hay asociación, se aplica REQ-002-05. Sobre carpetas y `..`, Shift+Enter funciona igual que Enter.
- **REQ-002-10 — Configuración de `.ps1`.** La clave `ps1.action` del `.properties` admite:
  - `ask` (por defecto): pregunta, según REQ-002-03;
  - `run`: ejecuta sin preguntar, según REQ-002-04a;
  - `open`: abre con la asociación de Windows, como Shift+Enter.

  Un valor ausente o inválido equivale a `ask`. La clave se conserva al guardar la configuración
  (REQ-PER-01). Cuando exista el diálogo de Configuración (spec 001), también podrá elegirse allí.
- **REQ-002-11 — Consola de `.bat`/`.cmd` al terminar.** La clave `batch.keepConsoleOpen` admite:
  - `false` (por defecto): la consola **se cierra al terminar**, como en el Explorador (`cmd /c`);
  - `true`: la consola **queda abierta** al terminar (`cmd /k`), en la carpeta del script, para leer
    la salida o seguir escribiendo comandos.

  Un valor ausente o inválido equivale a `false`. No afecta a los `.ps1` (siempre usan `-NoExit`,
  REQ-002-04a) ni a los `.exe` de consola.
- **REQ-002-12 — Confirmar antes de ejecutar.** La clave `run.confirm` admite:
  - `false` (por defecto): no se pide confirmación, como en el Explorador;
  - `true`: antes de **ejecutar** un programa o script, la app muestra el diálogo
    **"¿Ejecutar «nombre»?"** con la ruta completa y los botones **Ejecutar** / **Cancelar**.
    **Cancelar es el botón predeterminado**, para que un Enter accidental no ejecute nada; Esc también cancela.

  La confirmación se aplica a:
  - Enter y Shift+Enter sobre `.exe`, `.com`, `.bat` y `.cmd`;
  - un `.ps1` con `ps1.action=run`. Con `ask`, el propio diálogo ya confirma y no se pregunta dos veces.

  No se aplica a abrir documentos (REQ-002-04). Un valor ausente o inválido equivale a `false`.
- **REQ-002-13 — Claves de configuración.** `ps1.action`, `batch.keepConsoleOpen` y `run.confirm` se
  leen del `.properties` al arrancar y se conservan al guardar (REQ-PER-01). Cuando exista el
  diálogo de Configuración (spec 001), también podrán cambiarse allí.

### Opciones consideradas para `.ps1` (decisión: D, por defecto `ask`)

| Opción | Comportamiento | A favor | En contra |
|--------|----------------|---------|-----------|
| **A. Igual que Windows** | Abre con la aplicación asociada (normalmente el Bloc de notas) | Seguro, sin sorpresas, igual al Explorador | El usuario no puede ejecutar el script desde la app |
| **B. Ejecutar** | `powershell.exe -NoExit -File "<script>"` en una consola nueva, con su carpeta como directorio de trabajo y **respetando** la `ExecutionPolicy` (sin `-ExecutionPolicy Bypass`) | Útil para quien trabaja con scripts | Un Enter accidental ejecuta código; con la política por defecto (`Restricted`) solo se ve un error |
| **C. Preguntar** | Diálogo "¿Qué hacer con script.ps1?": **Ejecutar** / **Editar** / **Cancelar**. "Editar" usa el editor de F4 | Explícito y seguro | Un paso más cada vez |
| **D. Configurable** | Clave `ps1.action = open \| run \| ask` en el `.properties` (y en el diálogo de la spec 001, cuando exista) | Cada usuario elige | Más configuración que mantener |

### Cambios respecto a la baseline

| Requisito baseline | Cambio | Nota |
|--------------------|--------|------|
| REQ-KEY-03 | modifica | Enter distingue entre ejecutables, scripts, `.ps1` y el resto; mensaje propio cuando no hay asociación |
| Tabla REQ-KEY (sección 2) | agrega | Shift+Enter = abrir con la asociación de Windows (REQ-002-09) |
| REQ-PER-01, REQ-PER-02 | modifica | Claves `ps1.action`, `batch.keepConsoleOpen` y `run.confirm` (REQ-002-10 a 13) |

## Criterios de aceptación

Archivos de prueba: copias de `C:\Windows\System32\whoami.exe` y `chcp.com`, un `.bat` y un
`.cmd` que escriben `%CD%` en un archivo y hacen `pause`, y un `.ps1` que escribe
`Get-Location` en un archivo. Todos van en una carpeta distinta del directorio desde el que se
lanzó la app.

| ID | Req. | Dado / Cuando / Entonces | Verificación |
|----|------|--------------------------|--------------|
| CA-01 | 01 | **Cuando** se pulsa Enter sobre `prueba.exe` (consola), **entonces** se abre una ventana de consola con su salida, y el directorio de trabajo es la carpeta del `.exe` | Manual |
| CA-02 | 01 | **Cuando** se pulsa Enter sobre una aplicación gráfica (p. ej. una copia de `notepad.exe`), **entonces** se abre su ventana y no aparece ninguna consola adicional | Manual |
| CA-03 | 02 | **Cuando** se pulsa Enter sobre `cwd.bat` y sobre `cwd.cmd`, **entonces** se abre una consola, el archivo generado contiene la carpeta del script y `pause` espera una tecla | Manual |
| CA-04 | 01, 02 | **Dado** un nombre de archivo con espacios, `&`, `(`, `)` y `ñ` (p. ej. `C:\t\a & b (año)\x.bat`), **cuando** se pulsa Enter, **entonces** se ejecuta correctamente | Manual |
| CA-05 | 03 | **Con** `ps1.action` ausente, **cuando** se pulsa Enter sobre `prueba.ps1`, **entonces** aparece "¿Qué hacer con «prueba.ps1»?". "Ejecutar" abre una consola de PowerShell que queda abierta y crea su archivo de salida en la carpeta del script; "Editar" abre el editor de F4; "Cancelar" no hace nada | Manual |
| CA-05a | 04a | **Dada** la política `Restricted` (o `AllSigned` con un script sin firmar), **cuando** se elige "Ejecutar", **entonces** la consola muestra el error de política de PowerShell y queda abierta; el script no se ejecuta | Manual |
| CA-05b | 04a | El comando construido para ejecutar un `.ps1` es `powershell.exe -NoExit -File <script>` y **no contiene** `-ExecutionPolicy` | JUnit (sobre el comando generado, sin ejecutarlo) |
| CA-06 | 04 | **Cuando** se pulsa Enter sobre `.txt`, `.pdf` y `.xlsx` (si están instalados), **entonces** se abren con su aplicación (regresión del comportamiento actual) | Manual |
| CA-07 | 05 | **Dado** `archivo.zzqx9`, **cuando** se pulsa Enter, **entonces** aparece el diálogo propio "No hay ninguna aplicación asociada a los archivos .zzqx9"; **y** "Abrir con…" abre el selector de Windows; **y** "Cancelar" no hace nada | Manual |
| CA-08 | 06 | **Dado** un `.exe` con manifiesto `requireAdministrator`, **cuando** se pulsa Enter, **entonces** aparece UAC; si se cancela, no se muestra ningún error duplicado de la app | Manual |
| CA-09 | 06 | **Dado** un `.exe` descargado con la marca de Internet (`Zone.Identifier`), **entonces** aparece la misma advertencia que en el Explorador | Manual |
| CA-10 | 08 | **Dado** un `.txt` renombrado a `.exe`, **cuando** se pulsa Enter, **entonces** aparece un diálogo con un mensaje legible del tipo "no es una aplicación válida" | Manual |
| CA-11 | 07 | **Mientras** se abre un programa lento en arrancar, **entonces** se puede seguir moviendo el cursor | Manual |
| CA-12 | 01–05 | La clasificación por extensión (mayúsculas y minúsculas, nombres sin extensión, `archivo.exe.txt` → "otro") se prueba sin JavaFX | JUnit |
| CA-13 | 05 | La detección de "sin asociación" se prueba con al menos `.txt` (con asociación) y `.zzqx9` (sin asociación) | JUnit (o Manual si depende del registro del equipo) |
| CA-14 | 09 | **Cuando** se pulsa Shift+Enter sobre `prueba.ps1`, **entonces** se abre en el Bloc de notas sin preguntar; sobre `prueba.exe` se ejecuta; sobre un `.zip` (con la spec 003) se abre en el Explorador en lugar de entrar | Manual |
| CA-15 | 09, 05 | **Cuando** se pulsa Shift+Enter sobre `archivo.zzqx9`, **entonces** aparece el mismo diálogo propio de "sin asociación" que con Enter | Manual |
| CA-16 | 10 | **Dados** `ps1.action=run`, `open`, `ask`, `xyz` o la clave ausente, **cuando** se carga la configuración, **entonces** la acción es la indicada (`xyz` y la ausente dan `ask`) y la clave se conserva al guardar | JUnit (`SettingsStoreTest`) |
| CA-17 | 10 | **Con** `ps1.action=run`, **cuando** se pulsa Enter sobre `prueba.ps1`, **entonces** se ejecuta sin diálogo; **con** `open`, se abre en el Bloc de notas | Manual |
| CA-18 | 11 | **Con** `batch.keepConsoleOpen` ausente, **cuando** se pulsa Enter sobre un `.bat` sin `pause`, **entonces** la consola se cierra al terminar; **con** `true`, queda abierta con el prompt en la carpeta del script | Manual |
| CA-19 | 11 | El comando construido para un `.bat` usa `cmd /c` con `false` y `cmd /k` con `true` | JUnit (sobre el comando generado) |
| CA-20 | 12 | **Con** `run.confirm=true`, **cuando** se pulsa Enter sobre `prueba.exe`, **entonces** aparece "¿Ejecutar «prueba.exe»?" con Cancelar como botón predeterminado: Enter o Esc no ejecutan nada y "Ejecutar" sí ejecuta. Lo mismo con Shift+Enter, `.bat` y `.ps1` con `ps1.action=run` | Manual |
| CA-21 | 12 | **Con** `run.confirm=true`, **cuando** se pulsa Enter sobre un `.txt` o un `.ps1` con `ps1.action=ask`, **entonces** no aparece el diálogo de confirmación (solo el de `.ps1`, en el segundo caso) | Manual |
| CA-22 | 11, 12, 13 | **Dados** valores válidos, inválidos (`si`, `1`) y ausentes de `batch.keepConsoleOpen` y `run.confirm`, **entonces** se cargan como `true`/`false` (inválido o ausente = `false`) y se conservan al guardar | JUnit (`SettingsStoreTest`) |

## Fuera de alcance

- Accesos directos `.lnk` (seguirlos o abrirlos) y `.url`.
- Otros tipos ejecutables o de script: `.msi`, `.vbs`, `.js`, `.wsf`, `.scr`, `.hta`, `.reg`.
  Siguen el comportamiento de REQ-002-04 en la medida en que `Desktop.open` lo permita. El plan
  debe documentar cuáles rechaza también el JDK.
- Ejecutar como administrador a petición ("Ejecutar como…").
- Pasar argumentos al programa, o una línea de comandos propia.
- PowerShell 7 (`pwsh.exe`) como intérprete alternativo.
- Abrir archivos dentro de un ZIP (spec 003).

## Decisiones (preguntas cerradas)

1. **`.ps1`:** es configurable (`ps1.action`) y, por defecto, pregunta Ejecutar / Editar / Cancelar.
   Se respeta la política de ejecución del equipo: nunca `-ExecutionPolicy Bypass`; si la política
   bloquea el script, se ve el error. *Decisión del usuario.* → REQ-002-03, 04a y 10.
2. **Shift+Enter** siempre abre con la asociación de Windows; Enter hace la acción propia de
   Iskay. *Decisión del usuario* (válida también para la spec 003). → REQ-002-09.
3. **La consola de `.bat`/`.cmd` al terminar** es configurable (`batch.keepConsoleOpen`): por
   defecto se cierra, como en el Explorador, y con `true` queda abierta. *Ajuste del usuario,
   2026-12-11* (reemplaza la recomendación adoptada antes). → REQ-002-11.
4. **La confirmación antes de ejecutar** es configurable (`run.confirm`): por defecto no se pide, y
   con `true` sí. *Ajuste del usuario, 2026-12-11* (reemplaza la recomendación adoptada antes). → REQ-002-12.
   Dos detalles propuestos al redactarlo: la confirmación también cubre Shift+Enter, y Cancelar es el botón predeterminado.
