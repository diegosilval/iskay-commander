# 001 — Tareas

Plan: [plan.md](plan.md) · **Bloqueado hasta que la spec esté Aprobada.**

Después de cada tarea, ejecuta `mvn test` y marca la casilla.

## Lógica sin JavaFX (`ops`)

- [ ] **T1 — `CommandTemplate.parse` con tokenizador e `InvalidTemplateException`.**
  - Prueba: `CommandTemplateTest` — `notepad.exe "{file}"` da 2 tokens; `cmd /c start "" vim "{file}"` conserva el token vacío; `notepad "{file}` y una cadena en blanco son inválidas (CA-03, CA-04).
- [ ] **T2 — Sustitución de `{file}`**, incluso dentro de un argumento, y la ruta al final si no hay marcador.
  - Prueba: `CommandTemplateTest#substitutesInsideArgument`, `#appendsFileWhenNoPlaceholder` (CA-01, CA-02).
- [ ] **T3 — `ProgramResolver`** inyectable (carpetas y extensiones) más `system()`.
  - Prueba: `ProgramResolverTest` con `@TempDir` — `code` se resuelve a `code.cmd`; las rutas absolutas existentes y las inexistentes; las mayúsculas en las extensiones (CA-06).
- [ ] **T4 — `CommandBuilder` y `LaunchPlan`:** detección de cmd/.cmd/.bat y programa envuelto tras `start`.
  - Prueba: `CommandBuilderTest#reportsWrappedProgram` (CA-07) y `#detectsCmdFiles`.
- [ ] **T5 — Seguridad con cmd:** la ruta ya entre comillas y el rechazo de `%` (`UnsafePathException`).
  - Prueba: `CommandBuilderTest#quotesPathForCmd`, `#rejectsPercentForCmd`, `#doesNotQuoteForPlainExe` (CA-08).
- [ ] **T6 — `ExternalTools.prepare/launch(LaunchPlan)`:** directorio de trabajo, `DISCARD` y `stdin` NUL; quitar `openWith`.
  - Prueba: `ExternalToolsTest#preparesWorkingDirAndRedirects` sobre el `ProcessBuilder`, sin iniciarlo (CA-09).

## Configuración (`app`)

- [ ] **T7 — `ExternalPrograms`, `Settings`, `SettingsStore`:** claves `*.command`, la migración y el valor por defecto en `AppConfig`.
  - Prueba: `SettingsStoreTest#migratesOldKeys` (CA-05), `#roundTripsQuotes`, `#defaultsToNotepadTemplate`.

## UI (`ui`)

- [ ] **T8 — F3/F4 con `CommandBuilder`** en el hilo `launcher`, y el diálogo `askProgramNotFound` con sus cuatro opciones.
  - Prueba: Manual — CA-10 (vim inexistente), y M11 de la baseline con Notepad (regresión).
- [ ] **T9 — Aviso de ruta insegura** (`%` con cmd) que ofrece abrir con Notepad.
  - Prueba: Manual — F4 sobre `100%.txt` con una plantilla vim; también abrir `a&b.txt` (CA-08).
- [ ] **T10 — `SettingsDialog`:** ajustes predefinidos, validación en vivo, Restablecer, Aceptar y Cancelar.
  - Prueba: Manual — CA-14; Cancelar no cambia nada.
- [ ] **T11 — "Examinar…"** con `FileChooser` (`*.exe`, `*.cmd`, `*.bat`).
  - Prueba: Manual — CA-15.
- [ ] **T12 — F9 y el botón "F9 Config"**, y `setOnProgramsChanged` conectado a `SettingsStore.save` (guardado inmediato).
  - Prueba: Manual — CA-13 (revisar el `.properties` antes de cerrar la app).
- [ ] **T13 — Prueba con editores reales.**
  - Prueba: Manual — CA-11 (vim en una terminal nueva, la app sigue respondiendo), CA-12 (VS Code con una ruta con espacios) y gVim.

## Cierre

- [ ] `mvn package` en verde.
- [ ] Lista de verificación manual de la baseline: pasos M1, M5, M10, M11 y M13.
- [ ] ADR-0005 creado y agregado a `docs/decisions/README.md`.
- [ ] Spec en estado **Implementada**, con las desviaciones anotadas.
- [ ] `000-baseline/spec.md` actualizada: REQ-EXT-01/02/03, REQ-PER-01/02, REQ-KEY-07/08, REQ-PAN-01 y un paso manual nuevo para F9.
- [ ] `CHANGELOG.md`: entrada en `[Sin publicar]` → Agregado / Cambiado (migración de claves).
- [ ] README: el atajo F9 y la sección Configuración con ejemplos de plantillas (Notepad++, VS Code, gVim, vim).
