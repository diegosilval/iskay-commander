# NNN — Plan técnico

Spec: [spec.md](spec.md) · Requiere spec en estado **Aprobada** antes de implementar.

## Diseño

Explica cómo se resuelve. Incluye un diagrama (Mermaid) si ayuda. Respeta las convenciones de
[CLAUDE.md](../../../CLAUDE.md):
- lógica sin JavaFX en `model`/`ops`;
- UI solo en el hilo FX;
- operaciones largas en `Task` (`OperationRunner`);
- atajos con `addEventFilter`.

## Clases afectadas

| Paquete | Clase | Cambio (nueva / modificada) | Descripción |
|---------|-------|-----------------------------|-------------|
| ops | `…` | nueva | … |
| ui  | `…` | modificada | … |

## Datos y configuración

Claves nuevas o modificadas del `.properties`, formatos y compatibilidad con archivos
existentes (migración).

## Riesgos y mitigaciones

| Riesgo | Impacto | Mitigación |
|--------|---------|------------|
| … | alto / medio / bajo | … |

## Estrategia de pruebas

- **JUnit:** qué lógica se cubre y con qué casos límite.
- **Manual:** qué pasos de la lista de verificación de la baseline se repiten y cuáles se agregan.

## ADR

¿Esta decisión merece un ADR en `docs/decisions/`? Si la respuesta es sí, enlázalo.
