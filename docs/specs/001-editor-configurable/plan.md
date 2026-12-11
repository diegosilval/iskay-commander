# 001 — Plan técnico

Spec: [spec.md](spec.md) · **No se implementa hasta que la spec esté Aprobada.**

## Diseño

Toda la lógica del comando (análisis, sustitución, resolución, seguridad con `cmd`) va en `ops`,
sin JavaFX y probada con JUnit. La UI solo muestra diálogos y delega en esa lógica.

```mermaid
flowchart LR
    F4["F4 / F3<br/>CommanderActions"] -->|hilo launcher| L["ExternalTools.launch(plantilla, archivo)"]
    L --> P["CommandTemplate.parse()"]
    P --> R["ProgramResolver.resolve()<br/>PATH + PATHEXT"]
    R -->|no encontrado| NF["ProgramNotFoundException"]
    R -->|ok| B["CommandBuilder.build()<br/>{file}, comillas cmd, regla %"]
    B --> PB["ProcessBuilder<br/>dir = carpeta del archivo<br/>stdout/err DISCARD, stdin NUL"]
    NF -->|Platform.runLater| FD["Diálogo 'No se encontró el editor'<br/>Notepad / Siempre / Configuración / Cancelar"]
    FD -->|Usar Notepad siempre| CB["onProgramsChanged → SettingsStore.save"]
    CFG["F9 → SettingsDialog"] -->|Aceptar| CB
```

### Modelo de la plantilla

- **`CommandTemplate`** (record, `ops`) guarda el texto original y la lista de tokens.
  - `parse(String)` devuelve la plantilla o lanza `InvalidTemplateException` con un mensaje legible.
  - Tokenizador: los espacios separan, las comillas agrupan y se eliminan, `""` produce un token vacío, y una comilla sin cerrar es un error.
- **`ProgramResolver`** (`ops`) recibe en el constructor la lista de carpetas de búsqueda y las extensiones.
  - `ProgramResolver.system()` usa la carpeta de Windows, `System32`, `PATH` y `PATHEXT`.
  - Las pruebas inyectan carpetas de `@TempDir`.
  - `resolve(String)` devuelve `Optional<Path>`.
- **`LaunchPlan`** (record, `ops`) contiene el programa resuelto, el programa envuelto (si lo hay), los argumentos finales y el directorio de trabajo.
  - `CommandBuilder.build(template, file, resolver)` produce el `LaunchPlan` o lanza `ProgramNotFoundException(nombre)` / `UnsafePathException(motivo)`.
- **Detección de `cmd`.** Un comando "pasa por cmd" si el programa resuelto es `cmd.exe` o su extensión es `.cmd` o `.bat`.
  - En ese caso, el token que contiene `{file}` se entrega **ya entre comillas** (`"C:\a&b.txt"`). `ProcessBuilder` no vuelve a poner comillas a un argumento que ya empieza y termina con `"`, así que `&`, `^`, `(` y `)` quedan protegidos. Los nombres de archivo en Windows no pueden contener `"`.
  - Si la ruta contiene `%`, se lanza `UnsafePathException`: no hay forma fiable de escapar `%` en una línea `cmd /c`.
  - Los `.cmd`/`.bat` resueltos (p. ej. `code.cmd`) se ejecutan como `cmd.exe /d /s /c "<línea completa>"`, para que las reglas de comillas de `/s` sean predecibles.
- **Programa envuelto.** Si el programa es `cmd` y los argumentos contienen `start`, se busca el primer token después de `start` que no sea el título (el primer argumento entre comillas, aunque esté vacío) ni una opción `/x`. Ese token se resuelve también.
- **`ExternalTools`**
  - `prepare(LaunchPlan)` devuelve un `ProcessBuilder` sin iniciar, para poder probarlo.
  - `launch(LaunchPlan)` lo inicia con `redirectOutput/Error(DISCARD)` y `redirectInput(NUL)`.
  - Desaparece `openWith(String, Path)`.

### Configuración

- **`ExternalPrograms`** (record, `ops`) tiene `viewerCommand` y `editorCommand`. Lo usan `ui` y `app`, sin que `ui` dependa de `app`.
- **`Settings`** reemplaza `viewer`/`editor` por `ExternalPrograms programs`.
- **`SettingsStore`** lee primero `viewer.command`/`editor.command`; si faltan, migra `viewer`/`editor` (REQ-001-04). `save` escribe solo las claves nuevas.
- **`CommanderWindow`** expone:
  - `setExternalPrograms(ExternalPrograms)`;
  - `setOnProgramsChanged(Consumer<ExternalPrograms>)`. `IskayApp` lo conecta a `SettingsStore.save` para guardar al momento, sin esperar a `stop()`.

### UI

- **`SettingsDialog`** (`ui`, nueva) es un `Dialog<ExternalPrograms>` con:
  - dos `ComboBox<String>` editables, con los ajustes predefinidos;
  - un botón "Examinar…" (`FileChooser` con filtro `*.exe;*.cmd;*.bat`) por campo;
  - una etiqueta de validación por campo, que se actualiza al escribir con una pausa de 250 ms (la resolución es barata, pero así no se recalcula en cada tecla);
  - los botones Restablecer Notepad, Aceptar y Cancelar.
- **`Dialogs.askProgramNotFound(owner, kind, program)`** devuelve un enum `NotFoundChoice { NOTEPAD_ONCE, NOTEPAD_ALWAYS, OPEN_SETTINGS, CANCEL }`.
- **`CommanderActions.openCurrentWith`**:
  1. Arma el `LaunchPlan` en el hilo `launcher`.
  2. Ante `ProgramNotFoundException` o `IOException` del sistema (`CreateProcess error=2`), hace `Platform.runLater` y muestra el diálogo de no encontrado.
  3. Ante `UnsafePathException`, muestra un aviso y ofrece abrir con Notepad.
- **F9:** una entrada en el `switch` de `CommanderWindow.handleGlobalKey` y un botón en `FunctionKeyBar`.

## Clases afectadas

| Paquete | Clase | Cambio | Descripción |
|---------|-------|--------|-------------|
| ops | `CommandTemplate` | nueva | Análisis y tokens de la plantilla |
| ops | `InvalidTemplateException` | nueva | Error de sintaxis con mensaje legible |
| ops | `ProgramResolver` | nueva | Búsqueda en PATH, PATHEXT y carpetas del sistema; inyectable |
| ops | `CommandBuilder`, `LaunchPlan` | nuevas | Sustitución de `{file}`, detección de cmd, programa envuelto, regla `%` |
| ops | `ProgramNotFoundException`, `UnsafePathException` | nuevas | Errores de dominio |
| ops | `ExternalPrograms` | nueva | Par visor/editor |
| ops | `ExternalTools` | modificada | `prepare`/`launch(LaunchPlan)`; se elimina `openWith` |
| app | `AppConfig` | modificada | `DEFAULT_COMMAND = "notepad.exe \"{file}\""` y ajustes predefinidos |
| app | `Settings`, `SettingsStore` | modificadas | Claves nuevas y migración |
| app | `IskayApp` | modificada | Conecta `onProgramsChanged` con el guardado |
| ui | `SettingsDialog` | nueva | Diálogo de configuración |
| ui | `Dialogs` | modificada | `askProgramNotFound`, aviso de ruta insegura |
| ui | `CommanderActions` | modificada | F3/F4 con `LaunchPlan`, la alternativa y `settings()` |
| ui | `CommanderWindow`, `FunctionKeyBar` | modificadas | F9 y el botón "F9 Config" |

## Datos y configuración

```properties
viewer.command=notepad.exe "{file}"
editor.command=cmd /c start "" vim "{file}"
```

- **Migración:** `editor=C:\Tools\ed.exe` se convierte en `editor.command="C:\Tools\ed.exe" "{file}"`.
- `Properties` escapa `\` y `:` al guardar. Hay que probar que el ciclo guardar → cargar devuelve la plantilla exacta, comillas incluidas.

## Riesgos y mitigaciones

| Riesgo | Impacto | Mitigación |
|--------|---------|------------|
| Inyección o rotura de comandos vía `cmd` con nombres de archivo que contienen `&` o `^` | Alto | Pasar la ruta ya entre comillas a las plantillas que usan cmd, rechazar `%`, y probar con JUnit (argumentos generados) y a mano (`a&b.txt`, `x^y.txt`, `100%.txt`) |
| Reglas de comillas de `cmd /c` en los `.cmd` (`code.cmd`) | Medio | `cmd /d /s /c "…"` y prueba manual con VS Code y rutas con espacios |
| Un editor que escribe en stdout (p. ej. `code`) se bloquea porque nadie lee el pipe | Medio | `Redirect.DISCARD` y `stdin` NUL (CA-09). Esto también corrige un riesgo latente del código actual |
| Falso "no encontrado" (programa registrado solo en *App Paths*) | Medio | "Examinar…", "¿Guardar de todos modos?" y "Configuración…" en el diálogo de alternativa |
| `start` muestra su propio error de Windows si el programa envuelto no existe | Bajo | Verificar el programa envuelto antes de lanzar (REQ-001-07) |
| Romper el `.properties` de usuarios existentes | Medio | Migración y prueba con un archivo de la versión 0.1.0 |
| El diálogo de configuración bloquea el hilo FX al resolver | Bajo | La resolución solo revisa unos cuantos archivos, y se aplica una pausa de 250 ms |

## Estrategia de pruebas

- **JUnit (`ops`):**
  - `CommandTemplateTest`: tokenizado, comillas, `""`, comillas sin cerrar, vacío, `{file}` dentro de un argumento, ausencia de `{file}`.
  - `ProgramResolverTest`: con `@TempDir`, un PATH falso y PATHEXT; rutas absolutas y relativas; programa inexistente.
  - `CommandBuilderTest`: detección de cmd y de `.cmd`; programa envuelto tras `start ""` y opciones `/min`; comillas en la ruta; rechazo de `%`; directorio de trabajo; redirecciones (sobre `ExternalTools.prepare`).
- **JUnit (`app`):** `SettingsStoreTest`, con las claves nuevas, la migración desde 0.1.0 y el ciclo exacto con comillas.
- **Manual:** CA-10 a CA-15, más los pasos M11 de la baseline con Notepad (regresión).

## ADR

Sí: **ADR-0005 — Plantillas de comando y ejecución vía `cmd` para editores externos**. Debe
registrar el formato `{file}`, las reglas de comillas y `%`, y por qué no se usa el registro (*App Paths*).
