# 001 — Visor y editor configurables con plantilla de comando

- **Estado:** Borrador
- **Autor:** —
- **Fecha:** 2026-12-11
- **Aprobada por / fecha:** —

## Problema

Hoy F3 y F4 lanzan `ProcessBuilder(programa, archivo)`, con el programa tomado de las claves
`viewer`/`editor` del `.properties` (baseline REQ-EXT-01/02). Eso tiene varias limitaciones:

- **No se pueden pasar argumentos** (p. ej. `code --reuse-window`, `gvim --remote-tab-silent`).
- **Los editores de consola como `vim` no sirven.** En Windows necesitan una ventana de terminal nueva; si se lanzan directamente, no tienen consola visible.
- **Algunos editores habituales no arrancan.** `code` es `code.cmd`, y `ProcessBuilder` no lo encuentra si solo se escribe `code`.
- **Hay que editar el archivo a mano** y reiniciar la app para cambiar el programa.
- **Si el programa no existe**, el usuario solo ve un error técnico y no tiene una salida fácil.

## Requisitos

### Configuración

- **REQ-001-01 — Plantilla de comando.** El visor (F3) y el editor (F4) deben configurarse con una
  plantilla de comando en el `.properties`, con las claves `viewer.command` y `editor.command`.
  Ejemplo: `editor.command=notepad.exe "{file}"`.
- **REQ-001-02 — Sintaxis de la plantilla.**
  - Los argumentos se separan por espacios.
  - Las comillas dobles agrupan un argumento y se eliminan; `""` produce un argumento vacío.
  - `{file}` se reemplaza por la ruta absoluta del archivo, también dentro de un argumento (`--file={file}`).
  - Si la plantilla no contiene `{file}`, la ruta se agrega como último argumento.
  - Una plantilla vacía, o con comillas sin cerrar, es inválida.
- **REQ-001-03 — Valores por defecto.** Ambas claves valen por defecto `notepad.exe "{file}"`.
- **REQ-001-04 — Migración.** Si el `.properties` tiene las claves antiguas `viewer`/`editor` y no tiene
  las nuevas, se convierten en `"<programa>" "{file}"`. Al guardar se escriben solo las claves nuevas.

### Ejecución

- **REQ-001-05 — Lanzamiento.** F3 y F4 ejecutan la plantilla sobre el archivo del cursor:
  - el directorio de trabajo es la carpeta del archivo;
  - la salida estándar y la de error del programa se descartan, y la entrada es vacía;
  - el lanzamiento ocurre fuera del hilo de JavaFX.
  - Sobre una carpeta o sobre `..` no hacen nada (como hoy).
- **REQ-001-06 — Resolución del programa.** El programa (primer argumento) se busca así:
  - si es una ruta, se verifica que exista;
  - si es un nombre, se busca en la carpeta de Windows, en `System32` y en cada carpeta del `PATH`, probando las extensiones de `PATHEXT` cuando el nombre no tiene extensión.
  - Así funcionan `code` (`code.cmd`) y `gvim` (`gvim.exe`).
- **REQ-001-07 — Editores de consola.** Se admite la forma `cmd /c start "" <programa> "{file}"`.
  En este caso también se verifica que exista el programa envuelto (el primer argumento después
  de `start`, su título y sus opciones `/x`).
- **REQ-001-08 — Rutas con caracteres especiales.** Las rutas con espacios, `&`, `^`, `(` y `)` deben
  abrirse correctamente con cualquier plantilla, incluidas las que pasan por `cmd`. Si una
  plantilla pasa por `cmd` (`cmd ...`, `.cmd` o `.bat`) y la ruta contiene `%`, no se ejecuta.
  En su lugar se avisa al usuario (cmd expandiría variables) y se ofrece abrir el archivo con Notepad.

### Programa no encontrado

- **REQ-001-09 — Aviso con alternativa.** Si el programa configurado (o el envuelto) no se encuentra,
  o si el sistema rechaza iniciarlo, se muestra el diálogo "No se encontró el editor «X»" con estas opciones:
  - **Abrir con Notepad**: solo esta vez.
  - **Usar Notepad siempre**: abre el archivo con Notepad y guarda `notepad.exe "{file}"` en la clave correspondiente.
  - **Configuración…**: abre el diálogo de configuración.
  - **Cancelar**.

### Diálogo de configuración

- **REQ-001-10 — Apertura.** F9 y un botón nuevo "F9 Config" en la barra inferior abren el diálogo
  modal "Configuración". El diálogo tiene un campo para el **Visor (F3)** y otro para el **Editor (F4)**.
- **REQ-001-11 — Ajustes predefinidos.** Cada campo es editable y ofrece estas opciones:

  | Opción | Plantilla |
  |--------|-----------|
  | Notepad | `notepad.exe "{file}"` |
  | Notepad++ | `"C:\Program Files\Notepad++\notepad++.exe" "{file}"` |
  | VS Code | `code "{file}"` |
  | gVim | `gvim "{file}"` |
  | Vim (consola) | `cmd /c start "" vim "{file}"` |
- **REQ-001-12 — Examinar.** Un botón "Examinar…" por campo permite elegir un `.exe`, `.cmd` o `.bat` y
  escribe `"<ruta elegida>" "{file}"` en el campo.
- **REQ-001-13 — Validación en vivo.** Bajo cada campo se muestra si la plantilla es válida y si el
  programa se encontró, con la ruta resuelta (o el motivo del error).
- **REQ-001-14 — Guardar.** Al pulsar "Aceptar":
  - Una plantilla inválida (por sintaxis) impide guardar.
  - Si un programa no se encontró, se pregunta "¿Guardar de todos modos?".
  - Lo guardado se aplica al instante y se escribe al momento en el `.properties`, sin esperar a cerrar la app.
- **REQ-001-15 — Restablecer.** "Restablecer Notepad" pone ambos campos en `notepad.exe "{file}"`.
  "Cancelar" cierra el diálogo sin cambios.

### Cambios respecto a la baseline

| Requisito baseline | Cambio | Nota |
|--------------------|--------|------|
| REQ-EXT-01, REQ-EXT-02 | modifica | El programa pasa a ser una plantilla de comando (REQ-001-01 a 07) |
| REQ-EXT-03 | modifica | El error al lanzar se convierte en el diálogo con alternativa (REQ-001-09) |
| REQ-PER-01, REQ-PER-02 | modifica | Claves `viewer.command`/`editor.command`, con migración (REQ-001-04) |
| REQ-KEY-07, REQ-KEY-08 | modifica | Se agregan la tecla F9 y su botón |
| REQ-PAN-01 | modifica | La barra inferior tiene el botón "F9 Config" |

## Criterios de aceptación

| ID | Requisito | Dado / Cuando / Entonces | Verificación |
|----|-----------|--------------------------|--------------|
| CA-01 | 01, 02 | **Dado** `code --reuse-window "{file}"`, **cuando** se aplica a `C:\a b\x.txt`, **entonces** el comando es `[code, --reuse-window, C:\a b\x.txt]` | JUnit |
| CA-02 | 02 | **Dada** una plantilla sin `{file}` (`notepad.exe`), **entonces** la ruta queda como último argumento | JUnit |
| CA-03 | 02 | **Dadas** `""`, `notepad "{file}` y `   `, **entonces** el análisis es inválido y el mensaje lo explica | JUnit |
| CA-04 | 02 | **Dado** `cmd /c start "" vim "{file}"`, **entonces** los argumentos son `[cmd, /c, start, "", vim, <ruta>]`, con el argumento vacío conservado | JUnit |
| CA-05 | 04 | **Dado** un `.properties` con `editor=C:\Tools\ed.exe`, **cuando** se carga, **entonces** `editor.command` es `"C:\Tools\ed.exe" "{file}"`; **y** al guardar no queda la clave `editor` | JUnit |
| CA-06 | 06 | **Dados** un `PATH` simulado con `tools\code.cmd` y `PATHEXT=.EXE;.CMD`, **cuando** se resuelve `code`, **entonces** se obtiene `tools\code.cmd`; **y** `noexiste` no se resuelve | JUnit |
| CA-07 | 07 | **Dado** `cmd /c start "" vim "{file}"` y vim inexistente, **entonces** la verificación informa que no se encuentra «vim» (no «cmd») | JUnit |
| CA-08 | 08 | **Dada** una plantilla que pasa por cmd y la ruta `C:\t\a&b.txt`, **entonces** el argumento de la ruta llega entre comillas; **y** con `C:\t\100%.txt` se rechaza con el motivo | JUnit + Manual |
| CA-09 | 05 | **Cuando** se construye el proceso, **entonces** el directorio de trabajo es la carpeta del archivo y la salida se descarta | JUnit (sobre el `ProcessBuilder` sin iniciarlo) |
| CA-10 | 09 | **Dado** `editor.command=cmd /c start "" vim "{file}"` sin vim instalado, **cuando** se pulsa F4 sobre `a.txt`, **entonces** aparece "No se encontró el editor «vim»"; "Abrir con Notepad" abre `a.txt`; "Usar Notepad siempre" además deja `editor.command=notepad.exe "{file}"` en el archivo | Manual |
| CA-11 | 07 | **Con** vim instalado y `cmd /c start "" vim "{file}"`, **cuando** se pulsa F4, **entonces** se abre una ventana de terminal nueva con vim editando el archivo, y Iskay Commander sigue respondiendo | Manual |
| CA-12 | 06 | **Con** VS Code instalado y `code "{file}"`, **cuando** se pulsa F4, **entonces** el archivo se abre en VS Code | Manual |
| CA-13 | 10–14 | **Cuando** se pulsa F9, se elige "gVim" y se pulsa Aceptar, **entonces** el `.properties` contiene `editor.command=gvim "{file}"` antes de cerrar la app, y F4 usa gVim de inmediato | Manual |
| CA-14 | 13, 14 | **Dado** el texto `notepad "{file}` en el campo, **entonces** la etiqueta indica el error de comillas y "Aceptar" no guarda | Manual |
| CA-15 | 12 | **Cuando** se usa "Examinar…" y se elige `C:\Program Files\Notepad++\notepad++.exe`, **entonces** el campo queda como `"C:\Program Files\Notepad++\notepad++.exe" "{file}"` | Manual |

## Fuera de alcance

- Programas distintos según la extensión del archivo (p. ej. `.md` con un editor y `.log` con otro).
- Más marcadores, como `{line}` o `{dir}`.
- Un visor interno de F3.
- Esperar a que el editor termine o detectar errores después de que arranque.
- Abrir varios archivos marcados en una sola llamada al editor.
- Usar Windows Terminal (`wt`) como envoltorio. Puede configurarse a mano, pero no se valida el programa envuelto.
- Leer las *App Paths* del registro para encontrar programas que no están en `PATH`. Para eso está "Examinar…".

## Preguntas abiertas

1. **Atajo del diálogo.** Se propone **F9**, que hoy está libre; en Total Commander abre el menú.
   Alternativa: Alt+O. → *Recomendación: F9, con su botón en la barra.*
2. **Plantilla sin `{file}`.** ¿Agregar la ruta al final (lo propuesto) o tratarla como inválida?
   → *Recomendación: agregarla, para que `notepad++.exe` a secas funcione.*
3. **"Usar Notepad siempre".** ¿Cambia solo la clave que falló o ambas? → *Recomendación: solo la que falló.*
