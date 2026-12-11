# Changelog

Todos los cambios relevantes de Iskay Commander se registran aquí.
Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/); versiones con
[SemVer](https://semver.org/lang/es/). Cada entrada enlaza la spec que la originó.

## [Sin publicar]

## [0.2.0] - 2026-12-11

### Cambiado
- **El proyecto se llama ahora Iskay Commander** (antes JCommander; *iskay* = "dos" en quechua).
  Ver [ADR-0004](docs/decisions/0004-renombrar-a-iskay-commander.md).
  - Paquetes `com.jcommander` → `com.iskay`; clase `JCommanderApp` → `IskayApp`.
  - Maven `com.iskay:iskay`; el JAR es ahora `iskay-<versión>.jar`.
  - Título de la ventana "Iskay Commander".
  - La configuración pasa a `%USERPROFILE%\.iskay.properties`. La primera vez se copia
    automáticamente desde `.jcommander.properties`, que se conserva sin cambios.

### Agregado
- Documentación para Spec-Driven Development: `CLAUDE.md`, `docs/architecture.md`,
  la spec [000-baseline](docs/specs/000-baseline/spec.md), plantillas de spec, plan y tareas,
  y los ADR 0001–0003.
- Spec propuesta (sin implementar): [001-editor-configurable](docs/specs/001-editor-configurable/spec.md).
- Licencia [Apache 2.0](LICENSE) y archivo [NOTICE](NOTICE), que declara que el JAR incluye
  OpenJFX (GPLv2 con Classpath Exception).
- CI en GitHub Actions (`ci.yml`): `mvn -B verify` en Windows con Java 25 para las ramas
  `spec/**` e `infra/**` y los PR a `main`.
- Release automático (`release.yml`): cada versión nueva del `pom.xml` que llega a `main` se
  publica como `vX.Y.Z` con el JAR `iskay-X.Y.Z-windows.jar`.
  Ver [ADR-0005](docs/decisions/0005-release-automatico-desde-main.md).
- README: secciones "Descargar" y "Licencia". `CLAUDE.md`: ramas `infra/` y regla de versión.

## [0.1.0] - 2026-12-11

Primera versión funcional. Comportamiento descrito en [000-baseline](docs/specs/000-baseline/spec.md).

### Agregado
- Dos paneles con selector de unidad, campo de ruta, tabla (Nombre, Ext, Tamaño, Fecha) con
  orden por columna y línea de estado.
- Teclado al estilo Total Commander:
  - Tab cambia de panel; Enter abre o entra; Backspace sube.
  - Insert y Espacio marcan.
  - Ctrl+R refresca.
  - F3 a F10 ejecutan las acciones; Supr también borra.
- Copiar (F5), mover (F6), nueva carpeta (F7) y borrar (F8):
  - Diálogo de conflicto (Sobrescribir / Omitir / Sobrescribir todos / Cancelar).
  - Progreso cancelable en segundo plano.
- F3 y F4 abren el archivo con Notepad. El programa se configura con las claves `viewer` y `editor`.
- Persistencia de las rutas y del tamaño y la posición de la ventana en `%USERPROFILE%\.jcommander.properties`.
- JAR ejecutable con JavaFX incluido (`Launcher`) y `mvn javafx:run`.
- 28 pruebas JUnit 5 de la lógica de archivos, el modelo y la configuración.

[Sin publicar]: https://github.com/diegosilval/iskay-commander/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/diegosilval/iskay-commander/releases/tag/v0.2.0
[0.1.0]: #
