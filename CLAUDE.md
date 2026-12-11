# Iskay Commander

Administrador de archivos de dos paneles al estilo Total Commander, para Windows
(*iskay* = "dos" en quechua). Antes se llamaba de otra forma; ver
[ADR-0004](docs/decisions/0004-renombrar-a-iskay-commander.md). El nombre anterior solo puede aparecer en
`AppConfig.LEGACY_SETTINGS_FILE` (para la migración de la configuración) y en el registro histórico.
**No reescribas los ADR aceptados ni las entradas publicadas del CHANGELOG.**
Stack: **Java 25 + OpenJFX 25 (javafx-controls) + Maven**. Pruebas con **JUnit 5**.
No se usan otras librerías (ver [ADR-0003](docs/decisions/0003-sin-librerias-extra.md)).

## Comandos

| Acción | Comando |
|--------|---------|
| Compilar | `mvn compile` |
| Probar | `mvn test` |
| Ejecutar (desarrollo) | `mvn javafx:run` |
| Empaquetar (JAR con dependencias) | `mvn package` → `target/iskay-0.2.0.jar` |
| Ejecutar el JAR | `java -jar target/iskay-0.2.0.jar [carpetaIzq] [carpetaDer]` |

## Paquetes (`com.iskay`)

| Paquete | Responsabilidad | ¿JavaFX? |
|---------|-----------------|----------|
| `app`   | Arranque (`Launcher`, `IskayApp`), constantes (`AppConfig`), configuración persistente (`Settings`, `SettingsStore`) | Solo `IskayApp` |
| `ui`    | Ventana, paneles, atajos, diálogos, ejecución en segundo plano (`OperationRunner`, `ProgressDialog`) | Sí |
| `model` | `FileEntry`, listado (`DirectoryLister`) y orden (`FileOrdering`) | **No** |
| `ops`   | Copiar, mover, borrar y crear carpeta (`FileOperations`), conflictos, progreso, mensajes de error, programas externos | **No** |

Arquitectura y puntos de extensión: [docs/architecture.md](docs/architecture.md).

## Convenciones (obligatorias)

- **La lógica de archivos no depende de JavaFX.** `model` y `ops` no importan `javafx.*`.
  La UI se comunica con ellos mediante interfaces (`ProgressListener`, `ConflictResolver`).
  Toda lógica nueva va ahí y se prueba con JUnit y `@TempDir`.
- **La UI se toca solo desde el hilo de JavaFX.** Desde otro hilo, usa `Platform.runLater`
  o las propiedades del `Task` (`updateMessage`/`updateProgress`).
- **Las operaciones largas se ejecutan en un `javafx.concurrent.Task`** mediante `OperationRunner.run(...)`,
  que ya incluye el diálogo de progreso cancelable y el refresco final. Nunca se bloquea el hilo FX.
  Si el worker necesita preguntar algo al usuario, sigue el patrón de `FxConflictResolver`
  (un `FutureTask` en el hilo FX; solo el worker queda bloqueado).
- **Los atajos se registran con `addEventFilter(KeyEvent.KEY_PRESSED, ...)`**, nunca con `setOnKeyPressed`,
  porque `TableView` consume Tab, Espacio y Enter.
  - Atajos globales: en `CommanderWindow.handleGlobalKey`.
  - Atajos del panel: en `FilePanel.handleTableKey`.
- **El estilo va solo en `commander.css`.** Las pseudo-clases disponibles son `:active-panel`, `:marked` y `:directory`.
- **Clases pequeñas, un propósito cada una.** Los textos visibles van en español.
- **Los programas externos se lanzan fuera del hilo FX** (ver `CommanderActions.runExternal`).

## Flujo de trabajo: Spec-Driven Development (obligatorio)

**Ningún cambio funcional se hace sin una spec aprobada en `docs/specs/`.**

1. Copia `docs/specs/_template/` a `docs/specs/NNN-nombre-corto/`, con el siguiente número libre.
2. Escribe `spec.md` (problema, requisitos, criterios de aceptación, fuera de alcance) con
   `Estado: Borrador`. Compárala con [000-baseline](docs/specs/000-baseline/spec.md) para
   declarar qué requisitos actuales cambian.
3. **Pide la aprobación del usuario.** Solo con su aprobación explícita pasa a `Estado: Aprobada`.
4. Escribe `plan.md` (diseño, clases afectadas, riesgos) y `tasks.md` (tareas pequeñas, cada una con su prueba).
5. Implementa tarea por tarea. Ejecuta `mvn test` después de cada una y marca la casilla en `tasks.md`.
6. Al terminar:
   - En la spec, pon `Estado: Implementada` y anota cualquier desviación respecto al plan.
   - Actualiza `000-baseline/spec.md` para que siga describiendo el comportamiento actual.
   - Agrega una entrada en `CHANGELOG.md`, sección `[Sin publicar]`.
   - Si tomaste una decisión de arquitectura nueva, crea un ADR en `docs/decisions/`.

No necesitan spec: los refactors sin cambio de comportamiento, los arreglos que restauran el
comportamiento de la baseline y los cambios de documentación. Igual se registran en el CHANGELOG.

## Git

- **Nunca hagas commit directo en `main`.**
- **Cada spec se trabaja en su propia rama `spec/NNN-nombre-corto`**, creada desde `main` actualizado:
  ```bash
  git checkout main && git pull && git checkout -b spec/NNN-nombre-corto
  ```
- **Commits pequeños, en español, que empiecen con el número de la spec.**
  Por ejemplo: `004: diálogo de máscara`, `001: CommandTemplate con pruebas`.
  Lo ideal es un commit por tarea de `tasks.md`.
- **Los cambios que no son specs** (infraestructura, CI, licencia, versiones, documentación general)
  van en una rama `infra/nombre-corto`, también creada desde `main` actualizado.
  Sus commits no llevan número de spec; describen el cambio en español.
- **Cada rama que deba generar release sube la versión en `pom.xml` (SemVer) y agrega su entrada
  en `CHANGELOG.md`.** Al llegar a `main`, `release.yml` publica `vX.Y.Z` con el JAR; si la versión
  ya tiene tag, no publica nada. Ver [ADR-0005](docs/decisions/0005-release-automatico-desde-main.md).
- **Antes de proponer el merge**, `mvn package` debe terminar con **todas las pruebas en verde**.
  El CI (`ci.yml`) ejecuta `mvn -B verify` en Windows en cada push a `spec/**` e `infra/**`.
- **El merge a `main` y el push los hace el usuario.** Al terminar, solo avisa que la rama está
  lista: nombre de la rama, resumen de los commits y resultado de `mvn package`.
  No hagas merge, push ni abras PR por tu cuenta.

## Pruebas de la UI y advertencias

- No hay pruebas automáticas de la UI. Antes de cerrar una spec, recorre a mano la lista de
  verificación manual de la baseline.
- Si automatizas teclas en Windows, **no uses `SendKeys`**: escribe en la ventana que tenga
  el foco, que puede ser otra aplicación. Usa `PostMessage` dirigido a la ventana de la app.
  Ojo: F10 llega como `WM_SYSKEYDOWN` y no responde a un `WM_KEYDOWN` simulado.
- `Node.isFocused()`/`focusWithin` valen `false` cuando la ventana está en segundo plano.
  Para saber qué panel está activo se usa `scene.focusOwnerProperty()`.
- Las pruebas de la app real escriben `%USERPROFILE%\.iskay.properties`. Bórralo después
  si apunta a carpetas temporales.
