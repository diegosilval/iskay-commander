# ADR-0003 — Sin librerías fuera de JavaFX y JUnit 5

- **Estado:** Aceptada
- **Fecha:** 2026-12-11

## Contexto

Es una herramienta de escritorio pequeña. Cada dependencia agrega tamaño al JAR, superficie de
seguridad y mantenimiento (actualizaciones, licencias, CVEs).

## Decisión

Las únicas dependencias son:
- `org.openjfx:javafx-controls`, en runtime;
- `org.junit.jupiter:junit-jupiter`, solo en test.

Todo lo demás se resuelve con el JDK:
- `java.nio.file` para las operaciones de archivos;
- `Properties` para la configuración;
- `ProcessBuilder` y `Desktop` para los programas externos.

## Consecuencias

- **No hay librerías de iconos, logging, inyección de dependencias ni pruebas de UI (TestFX).** La UI se verifica a mano (lista de verificación de la baseline), por eso la lógica debe vivir en `model`/`ops`, donde sí se puede probar.
- Agregar una dependencia requiere un **ADR nuevo** que sustituya a este, con su justificación.
- Los plugins de Maven (compiler, surefire, shade, javafx) no cuentan como librerías.
