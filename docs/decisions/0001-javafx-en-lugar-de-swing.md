# ADR-0001 — JavaFX en lugar de Swing

- **Estado:** Aceptada
- **Fecha:** 2026-12-11

## Contexto

JCommander necesita una tabla con orden por columnas, estilo propio (look "Commander" azul) y
operaciones largas que no congelen la interfaz. El requerimiento inicial mencionaba tanto
`javafx.concurrent.Task` como `SwingWorker`.

## Decisión

Usar **OpenJFX 25 (`javafx-controls`)** para toda la UI. Las operaciones largas usan
`javafx.concurrent.Task`, **no** `SwingWorker`. La única pieza de AWT que se usa es
`java.awt.Desktop.open`, para abrir archivos con su aplicación asociada, y se llama fuera del hilo FX.

## Consecuencias

- **A favor:**
  - Todo el estilo se define en CSS (`commander.css`) con pseudo-clases.
  - `TableView` ordena con `sortPolicy`.
  - `Task` trae propiedades de progreso y mensaje que el diálogo enlaza directamente.
- **En contra:**
  - `TableView` consume Tab, Espacio y Enter, así que los atajos deben ir con `addEventFilter`.
  - JavaFX no viene en el JDK: hay que distribuirlo dentro del JAR (ver ADR-0002).
- Mezclar `SwingWorker` con JavaFX se considera un error de diseño.
