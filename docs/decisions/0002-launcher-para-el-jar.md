# ADR-0002 — Clase `Launcher` como main del JAR ejecutable

- **Estado:** Aceptada
- **Fecha:** 2026-12-11

## Contexto

Queremos un único JAR ejecutable (`java -jar`) que incluya JavaFX, generado con
`maven-shade-plugin`. Cuando la clase main extiende `javafx.application.Application`, el
lanzador de Java exige que JavaFX esté en el *module path*. Desde un JAR "fat" falla con
**"Error: JavaFX runtime components are missing"**.

## Decisión

- La clase main del manifiesto es `com.jcommander.app.Launcher`. **No extiende `Application`**; solo llama a `JCommanderApp.main(args)`.
- `javafx-maven-plugin` (`mvn javafx:run`) sigue apuntando directamente a `JCommanderApp`.
- El shade excluye `module-info.class` y las firmas, y agrega `Enable-Native-Access: ALL-UNNAMED` al manifiesto para evitar el aviso de acceso nativo de JDK 24+.

## Consecuencias

- `java -jar target/jcommander-1.0.0.jar` funciona sin instalar JavaFX.
- JavaFX muestra al arrancar "Unsupported JavaFX configuration: classes were loaded from unnamed module". Es inofensivo y es el costo de ejecutar JavaFX desde el classpath.
- El JAR incluye los nativos de **Windows** (los que Maven resuelve en la máquina donde se compila). Para otras plataformas habría que compilar en ellas o declarar clasificadores.
- **No hay que mover `main` a `JCommanderApp` en el manifiesto.**
