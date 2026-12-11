# ADR-0005 — Release automático desde main, versión tomada del pom.xml

- **Estado:** Aceptada
- **Fecha:** 2026-12-11

## Contexto

Hasta ahora el JAR se generaba a mano con `mvn package` y no había un lugar fijo de descarga.
La versión aparecía en dos sitios (`pom.xml` y `CHANGELOG.md`) que podían desalinearse, y el
tag de git se creaba a mano.

El JAR incluye las librerías nativas de JavaFX **del sistema operativo donde se compila**:
un JAR construido en Linux no arranca en Windows.

## Decisión

- **El `pom.xml` es la única fuente de la versión.** El tag y el release se llaman `vX.Y.Z`,
  con la versión del pom (SemVer, sin `-SNAPSHOT`).
- **Cada push a `main` intenta publicar** (`.github/workflows/release.yml`, también
  ejecutable a mano con `workflow_dispatch`):
  1. lee la versión con `mvn help:evaluate`;
  2. si el tag `vX.Y.Z` ya existe, termina sin error ("nada que hacer");
  3. ejecuta `mvn -B verify`; si falla, no hay release;
  4. crea el tag y el release con `gh release create` y `GITHUB_TOKEN`, sin acciones de terceros;
  5. adjunta el JAR como `iskay-X.Y.Z-windows.jar`;
  6. usa como notas la sección `## [X.Y.Z]` del `CHANGELOG.md` (script
     `.github/scripts/release-notes.ps1`) o, si no existe, `--generate-notes`.
- **El release se compila en `windows-latest`**, por las librerías nativas de JavaFX.
- **Cada rama que deba generar release sube la versión en `pom.xml` y agrega su entrada en
  `CHANGELOG.md`.** Una rama que no la sube no publica nada al llegar a `main`.
- El CI (`.github/workflows/ci.yml`) ejecuta `mvn -B verify` en Windows en las ramas `spec/**`
  e `infra/**` y en los PR a `main`.

## Consecuencias

- Publicar consiste en hacer merge a `main` de una rama con la versión nueva; no hay pasos manuales.
- Merge a `main` sin cambiar la versión (por ejemplo, solo documentación) es seguro: el workflow
  ve que el tag existe y termina.
- Olvidar subir la versión significa que el cambio no se publica hasta la siguiente versión.
- Solo se distribuye un JAR para Windows. Otras plataformas requerirían un job por sistema
  operativo y un nombre de artefacto por plataforma.
- Los tags `v*` los crea el workflow; crearlos a mano para una versión todavía no publicada
  hace que el workflow la dé por publicada y no suba el JAR.
