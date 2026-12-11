# Arquitectura de Iskay Commander

## 1. Componentes

```mermaid
flowchart TB
    subgraph app["app (arranque y configuración)"]
        Launcher --> IskayApp
        IskayApp --> SettingsStore
        SettingsStore --> Settings
        AppConfig
    end

    subgraph ui["ui (JavaFX, hilo FX)"]
        CommanderWindow --> FilePanelL["FilePanel (izq.)"]
        CommanderWindow --> FilePanelR["FilePanel (der.)"]
        CommanderWindow --> FunctionKeyBar
        CommanderWindow --> CommanderActions
        FunctionKeyBar --> CommanderActions
        FilePanelL --> FileColumns
        FilePanelL --> FileRow
        CommanderActions --> Dialogs
        CommanderActions --> OperationRunner
        CommanderActions --> FxConflictResolver
        OperationRunner --> ProgressDialog
        FxConflictResolver --> Dialogs
    end

    subgraph model["model (sin JavaFX)"]
        DirectoryLister --> FileEntry
        FileOrdering --> FileEntry
    end

    subgraph ops["ops (sin JavaFX)"]
        FileOperations --> ProgressListener
        FileOperations --> ConflictResolver
        FileOperations --> TreeStats
        ErrorMessages
        ExternalTools
    end

    IskayApp --> CommanderWindow
    FilePanelL --> DirectoryLister
    FilePanelL --> FileOrdering
    CommanderActions --> FileOperations
    CommanderActions --> ExternalTools
    OperationRunner -.->|implementa| ProgressListener
    FxConflictResolver -.->|implementa| ConflictResolver
    OperationRunner --> ErrorMessages
```

**Regla de dependencias:**
- `ui` puede usar `model` y `ops`.
- `model` y `ops` no conocen a `ui` ni a JavaFX.
- `app` arma todo. `ui` no importa clases de `app`; la configuración le llega por parámetros, por ejemplo `CommanderWindow.setExternalPrograms`.

## 2. Hilos

| Hilo | Qué corre ahí |
|------|---------------|
| JavaFX Application Thread | Toda la UI, el listado de carpetas (síncrono) y la creación de carpetas (F7) |
| `file-operation` (daemon, uno por operación) | El `Task` de `OperationRunner`: copiar, mover y borrar |
| `launcher` (daemon) | `Desktop.open` y `ProcessBuilder.start` de F3, F4 y Enter sobre un archivo |

El worker se comunica con la UI así:
- **Progreso:** `Task.updateMessage`/`updateProgress`, enlazados al `ProgressDialog`.
- **Preguntas:** `FxConflictResolver`, mediante un `FutureTask` en el hilo FX.
- **Fin:** `Platform.runLater(onFinished)`.

## 3. Flujo de una operación: F5 Copiar

```mermaid
sequenceDiagram
    actor U as Usuario
    participant S as Scene (eventFilter)
    participant CW as CommanderWindow
    participant CA as CommanderActions
    participant D as Dialogs
    participant OR as OperationRunner
    participant T as FileTask (worker)
    participant FO as FileOperations
    participant CR as FxConflictResolver
    participant PD as ProgressDialog

    U->>S: F5
    S->>CW: handleGlobalKey (consume)
    CW->>CA: copy()
    CA->>CA: targets() del panel activo y destino = dir del panel opuesto
    CA->>D: confirm("Copiar N elementos a: destino")
    D-->>CA: OK
    CA->>OR: run(window, "Copiando", work)
    OR->>T: new Thread(task).start()
    OR->>PD: show() si sigue corriendo tras 300 ms
    T->>FO: copy(items, destino)
    loop por archivo (bloques de 1 MB)
        FO->>T: onProgress(archivo, hechos, total)
        T-->>PD: updateMessage / updateProgress (bindings)
        FO->>T: isCancelled()?
    end
    opt el destino existe
        FO->>CR: resolve(origen, destino)
        CR->>D: askConflict (hilo FX, FutureTask)
        D-->>CR: Sobrescribir / Omitir / Todos / Cancelar
        CR-->>FO: ConflictChoice
    end
    T->>OR: Platform.runLater(onFinished(error?))
    OR->>PD: close()
    OR->>CW: refreshBoth(), focusActive()
    opt error
        OR->>D: error(ErrorMessages.describe(e))
    end
```

**Cancelación:**
1. El botón Cancelar llama a `task.cancel(false)`.
2. `FileOperations` lo detecta entre bloques y lanza `OperationCancelledException`.
3. El archivo a medio copiar se borra.

`onFinished` se ejecuta cuando el worker realmente terminó, no en el momento en que se pidió cancelar.

## 4. Puntos de extensión

| Quiero… | Dónde |
|---------|-------|
| Agregar un atajo o una tecla de función | Un método en `CommanderActions`, el `switch` de `CommanderWindow.handleGlobalKey` y un botón en `FunctionKeyBar` |
| Agregar un atajo propio del panel | `FilePanel.handleTableKey` |
| Agregar una operación de archivos | Un método en `FileOperations` (u otra clase de `ops`) que reciba `ProgressListener`, con su prueba `@TempDir`; desde la UI se ejecuta con `OperationRunner.run(window, título, progress -> …)` |
| Cambiar cómo se resuelven los conflictos | Otra implementación de `ConflictResolver`, por ejemplo una política "omitir todos" |
| Mostrar una columna nueva | `FileColumns.create()` y, si hace falta, un campo en el record `FileEntry` (y en `DirectoryLister`) |
| Cambiar el orden | `FileOrdering.withColumnOrder` (mantiene `..` y las carpetas arriba) |
| Cambiar los colores o el aspecto | `commander.css`, usando las pseudo-clases `:active-panel`, `:marked` y `:directory` (`FileRow`, `FilePanel`) |
| Lanzar programas externos | `ExternalTools`; los programas por defecto están en `AppConfig` |
| Persistir un valor nuevo | Un campo en el record `Settings`, en `SettingsStore.load/save` y en `IskayApp.stop` |
| Agregar un mensaje de error legible | `ErrorMessages.describe` (switch por tipo de excepción) |

## 5. Limitaciones conocidas

- El listado de carpetas es síncrono, en el hilo FX. Una unidad de red lenta puede congelar la UI un momento.
- El progreso de copiar y mover se mide en bytes y el de borrar en entradas. Antes de empezar, `TreeStats` recorre el árbol completo para calcular el total.
- F3 no tiene un visor interno: abre el programa externo configurado.
