# 004 — Selección por grupos con máscaras

- **Estado:** Aprobada
- **Autor:** —
- **Fecha:** 2026-12-11
- **Aprobada por / fecha:** el usuario, 2026-12-11 (ver la sección Decisiones)

## Problema

Hoy solo se puede marcar de uno en uno, con Insert o Espacio (REQ-KEY-05). Para copiar todos los
`*.java` de una carpeta con 300 archivos hay que marcarlos a mano. En Total Commander, las teclas
del teclado numérico `+`, `-` y `*` marcan, desmarcan e invierten la selección por grupos.

## Requisitos

Todas las acciones afectan solo al **panel activo**, y solo cuando el foco está en su tabla
(no en el campo de ruta, donde las teclas `+`, `-` y `*` deben escribirse normalmente).

### Atajos

- **REQ-004-01 — Seleccionar.** `+` del teclado numérico abre el diálogo **"Seleccionar"**.
- **REQ-004-02 — Deseleccionar.** `-` del teclado numérico abre el diálogo **"Deseleccionar"**.
- **REQ-004-03 — Invertir.** `*` del teclado numérico invierte la marca de cada **archivo** del
  panel. No abre ningún diálogo.
- **REQ-004-04 — Atajos alternativos para portátiles** sin teclado numérico (opciones A + B):
  - **A. Por carácter:** cualquier tecla que **escriba** `+`, `-` o `*` hace lo mismo que su
    equivalente del teclado numérico. Funciona igual con el teclado principal y con cualquier
    distribución. En el teclado español, `*` es Shift + la tecla `+`.
  - **B. Ctrl + carácter:** Ctrl + la tecla que escribe `+`, `-` o `*` hace lo mismo. Es la
    alternativa estable si en el futuro se agrega la búsqueda rápida tecleando nombres.
  - Ninguno de estos atajos actúa si el foco está en el campo de ruta o en un diálogo.

### Diálogo y máscaras

- **REQ-004-05 — El diálogo.** "Seleccionar" y "Deseleccionar" muestran:
  - un campo de máscara **editable**, con el texto seleccionado para reemplazarlo de inmediato;
  - una lista desplegable con las **últimas máscaras usadas en la sesión** (hasta 10, la más reciente primero, compartida por ambos diálogos);
  - una casilla **"Incluir carpetas"** (ver REQ-004-09).

  Enter acepta y Esc cancela. Al aceptar, el foco vuelve a la tabla y el cursor no se mueve.
- **REQ-004-06 — Valor inicial.** El campo muestra la última máscara usada en la sesión, o `*.*`
  si no hay ninguna. Las máscaras no se guardan al cerrar la app.
- **REQ-004-07 — Sintaxis.**
  - `*` equivale a cualquier secuencia de caracteres (incluida la vacía) y `?` a un carácter.
  - Se pueden indicar **varias máscaras separadas por `;`** (p. ej. `*.java;*.xml`). Se ignoran
    los espacios alrededor de cada una y las vacías (`*.java;;`).
  - La máscara se compara con el **nombre completo** (nombre + extensión).
  - Como en Windows, `*.*` y `*` coinciden con **todos** los archivos, incluidos los que no tienen extensión.
- **REQ-004-08 — Sin distinguir mayúsculas.** `*.JAVA` coincide con `Main.java`, y `ñ*` con
  `Ñandú.txt`. La comparación no depende del idioma del sistema.
- **REQ-004-09 — Carpetas.** Por defecto, **las carpetas no participan**, como en Total Commander.
  Con "Incluir carpetas" marcada, la máscara también se aplica a los nombres de carpeta (sin
  corchetes). El estado de la casilla se recuerda durante la sesión.
- **REQ-004-10 — `..` nunca se marca.** Ninguna acción (seleccionar, deseleccionar, invertir)
  marca la fila `..`.
- **REQ-004-11 — Efecto acumulativo.**
  - "Seleccionar" **agrega** marcas a las existentes, sin quitar ninguna.
  - "Deseleccionar" quita las marcas de lo que coincide y deja el resto.
  - "Invertir" afecta solo a los archivos; las carpetas mantienen su marca.
- **REQ-004-12 — Máscara inválida.** Si la máscara contiene `<`, `>`, `:`, `"`, `/`, `\` o `|`, se
  muestra un mensaje en el diálogo, no se cierra y no se aplica. Una máscara vacía tras quitar los espacios no hace nada.
- **REQ-004-13 — Estado.** La línea de estado se actualiza tras cada acción (REQ-PAN-06).
- **REQ-004-14 — Comprimidos.** Si la spec 003 está implementada, todo esto también funciona
  dentro de un comprimido.

### Opciones consideradas para los atajos alternativos (decisión: A + B)

En el teclado español, `+` es una tecla directa (junto a Enter), `-` también, y `*` es
Shift + la tecla `+`.

| Opción | Seleccionar / Deseleccionar / Invertir | A favor | En contra |
|--------|----------------------------------------|---------|-----------|
| **A. Por carácter escrito** | Cualquier tecla que **escriba** `+`, `-` o `*` (teclado principal o numérico) | Natural en un portátil; funciona con cualquier distribución de teclado | Ocupa esos caracteres si en el futuro se agrega la búsqueda rápida tecleando nombres |
| **B. Ctrl + tecla** | Ctrl + `+` / Ctrl + `-` / Ctrl + `*` (por carácter) | No choca con una futura búsqueda rápida | Es menos intuitivo; Ctrl + `+` suele asociarse al zoom en otras apps (aquí no existe) |
| **C. Atajos de letra** | Ctrl+`M` (marcar…), Ctrl+Shift+`M` (desmarcar…), Ctrl+`I` (invertir) | Independiente de la distribución | Hay que memorizarlos; no siguen a Total Commander |
| **D. Botones o menú** | Botones en la barra inferior | Fácil de descubrir | Ocupa espacio en la barra; no ayuda al uso con teclado |

Hoy no hay búsqueda rápida, así que la opción A da la experiencia más directa, y la B queda como
alternativa estable. Una futura spec de búsqueda rápida tendrá que declarar si modifica la opción A.

### Cambios respecto a la baseline

| Requisito baseline | Cambio | Nota |
|--------------------|--------|------|
| REQ-KEY (tabla de la sección 2) | agrega | `+`, `-`, `*` (numéricos y alternativos) |
| REQ-PAN-06 | sin cambios | La línea de estado ya cuenta las marcas |

## Criterios de aceptación

La lógica de las máscaras y de la selección va en `model` (sin JavaFX) y se prueba con JUnit.

| ID | Req. | Dado / Cuando / Entonces | Verificación |
|----|------|--------------------------|--------------|
| CA-01 | 07 | `*.java;*.xml` coincide con `A.java` y `b.XML`, pero no con `c.java.bak` ni `java` | JUnit |
| CA-02 | 07 | `*.*` y `*` coinciden con `README`, `a.txt` y `.gitignore`; `?.txt` coincide con `a.txt` pero no con `ab.txt` | JUnit |
| CA-03 | 08 | `*.JAVA` coincide con `Main.java`; `ñ*` coincide con `Ñandú.txt` | JUnit |
| CA-04 | 07, 12 | ` *.java ; ;*.md ` equivale a `*.java;*.md`; `a|b`, `*\*.txt` y `c:*` son inválidas con un mensaje | JUnit |
| CA-05 | 09, 10, 11 | **Dados** `..`, `[src]`, `[docs.java]`, `A.java`, `b.txt` y `b.txt` ya marcado, **cuando** se selecciona `*.java` sin carpetas, **entonces** quedan marcados `A.java` y `b.txt`; **y** con "Incluir carpetas" también `[docs.java]`; **y** `..` nunca | JUnit |
| CA-06 | 11 | **Cuando** se deselecciona `*.txt`, **entonces** solo se desmarca `b.txt` | JUnit |
| CA-07 | 03, 10, 11 | **Dados** `[src]` marcado, `A.java` marcado y `b.txt` sin marcar, **cuando** se invierte, **entonces** quedan `[src]` y `b.txt` marcados, `A.java` desmarcado, y `..` sin marcar | JUnit |
| CA-08 | 01, 05, 06 | **Cuando** se pulsa `+` del teclado numérico, **entonces** se abre "Seleccionar" con `*.*` (o la última máscara) seleccionado; con Enter se marca, con Esc no cambia nada, y la línea de estado se actualiza | Manual |
| CA-09 | 05, 06 | **Cuando** se usa `*.java` y luego se abre "Deseleccionar", **entonces** muestra `*.java` y la lista tiene `*.java` y `*.*` | Manual |
| CA-10 | 04 | **Con** el teclado principal (portátil, distribución española), **cuando** se pulsan `+`, `-` y Shift + `+` (`*`), **entonces** se abren "Seleccionar" y "Deseleccionar" y se invierte la selección | Manual |
| CA-10a | 04 | **Cuando** se pulsan Ctrl + `+`, Ctrl + `-` y Ctrl + Shift + `+` (Ctrl + `*`), con el teclado principal y con el numérico, **entonces** hacen lo mismo que CA-10 | Manual |
| CA-11 | — | **Con** el foco en el campo de ruta, **cuando** se escriben `+`, `-` y `*`, **entonces** aparecen en el texto y no se abre ningún diálogo | Manual |
| CA-12 | 06 | **Cuando** se cierra y se vuelve a abrir la app, **entonces** el diálogo vuelve a mostrar `*.*` | Manual |

## Fuera de alcance

- Máscaras de exclusión (en Total Commander, `*.java | Test*.java`).
- Seleccionar por fecha, tamaño o atributos, o por expresión regular.
- Guardar las máscaras entre sesiones (historial persistente).
- "Marcar todo" o "Desmarcar todo" sin diálogo (p. ej. Ctrl+A). Se pueden proponer en otra spec.
- Seleccionar con Shift+flechas o arrastrando el ratón.
- Búsqueda rápida tecleando el nombre.

## Decisiones (preguntas cerradas)

1. **Atajos alternativos:** opción **A + B**. *Decisión del usuario.* → REQ-004-04.
2. **Invertir y carpetas:** `*` invierte solo archivos y no depende de la casilla "Incluir
   carpetas" (sin estado oculto). *Se adoptó la recomendación; el usuario no indicó otra cosa.* → REQ-004-03 y 11.
3. **Separador de máscaras:** solo `;`, como Total Commander (la `,` no separa). *Se adoptó la
   recomendación; el usuario no indicó otra cosa.* → REQ-004-07.
4. **Carpetas:** por defecto no participan; la casilla "Incluir carpetas" las incluye. Está
   definido en REQ-004-09, como pedía el planteamiento original.
