# ADR-0004 — Renombrar el proyecto de "JCommander" a "Iskay Commander"

- **Estado:** Aceptada
- **Fecha:** 2026-12-11

## Contexto

El proyecto nació como "JCommander". Se decidió darle un nombre propio, con significado.
De paso, eso evita confundirlo con la librería Java homónima de análisis de argumentos
(`com.beust:jcommander`) en Maven y en las búsquedas.

## Decisión

El proyecto se llama **Iskay Commander**. *Iskay* significa "dos" en quechua, por los dos paneles.

| Elemento | Antes | Ahora |
|----------|-------|-------|
| Paquete raíz | `com.jcommander` | `com.iskay` |
| Clase `Application` | `JCommanderApp` | `IskayApp` |
| Maven `groupId` / `artifactId` | `com.jcommander` / `jcommander` | `com.iskay` / `iskay` |
| JAR | `jcommander-<versión>.jar` | `iskay-<versión>.jar` |
| Título de la ventana | JCommander | Iskay Commander |
| Configuración | `%USERPROFILE%\.jcommander.properties` | `%USERPROFILE%\.iskay.properties` |

**Migración de la configuración.** La primera vez que se carga la configuración, si no existe
`.iskay.properties` pero sí `.jcommander.properties`, se **copia** el archivo antiguo al nuevo
(`SettingsStore.migrateLegacyFile`).
- El formato y las claves no cambian, así que no hace falta transformarlo.
- El archivo antiguo no se modifica ni se borra: la migración no es destructiva, y una copia
  vieja de la app todavía puede usarlo.
- Una vez que existe el archivo nuevo, la migración no vuelve a ejecutarse.

**Registro histórico.** Los ADR 0001–0003 y las entradas del CHANGELOG anteriores a este cambio
conservan el nombre "JCommander" tal como se escribieron; no se reescriben.

## Consecuencias

- El nombre anterior solo puede aparecer en tres lugares:
  - la constante `AppConfig.LEGACY_SETTINGS_FILE`;
  - este ADR;
  - el registro histórico (ADR 0001–0003 y la entrada 0.1.0 del CHANGELOG).

  Cualquier otra aparición es un resto del renombrado.
- Los scripts o accesos directos que apunten a `jcommander-*.jar` deben actualizarse a `iskay-*.jar`.
- Si se vuelve a renombrar en el futuro, la migración tendrá que encadenar los dos nombres anteriores.
- La spec 001 reservaba el número ADR-0004 para su decisión sobre plantillas de comando. Ese ADR pasa a ser **ADR-0005**.
