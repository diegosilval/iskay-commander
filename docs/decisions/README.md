# Decisiones de arquitectura (ADR)

Registro breve de las decisiones que no deben revertirse sin discutirlas.
Formato: contexto, decisión y consecuencias. Para cambiar una decisión, crea un ADR nuevo
que la sustituya y marca la anterior como "Sustituida por ADR-XXXX".

| ADR | Título | Estado |
|-----|--------|--------|
| [0001](0001-javafx-en-lugar-de-swing.md) | JavaFX en lugar de Swing (Task, no SwingWorker) | Aceptada |
| [0002](0002-launcher-para-el-jar.md) | Clase `Launcher` como main del JAR ejecutable | Aceptada |
| [0003](0003-sin-librerias-extra.md) | Sin librerías fuera de JavaFX y JUnit 5 | Aceptada |
| [0004](0004-renombrar-a-iskay-commander.md) | Renombrar el proyecto a Iskay Commander (`com.iskay`, `.iskay.properties` con migración) | Aceptada |
| [0005](0005-release-automatico-desde-main.md) | Release automático desde `main`, versión tomada del `pom.xml` | Aceptada |
