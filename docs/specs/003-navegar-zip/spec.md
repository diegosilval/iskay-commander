# 003 — Navegar dentro de archivos ZIP y JAR (solo lectura)

- **Estado:** Aprobada
- **Autor:** —
- **Fecha:** 2026-12-11
- **Aprobada por / fecha:** el usuario, 2026-12-11 (ver la sección Decisiones)

## Problema

Hoy Enter sobre un `.zip` lo abre con la aplicación de Windows (el Explorador), y sobre un `.jar`
depende de la asociación del equipo (en el equipo de desarrollo no hay ninguna, así que aparece
el selector "Abrir con"). Para ver qué contiene un comprimido hay que salir de Iskay Commander.
Total Commander permite entrar a un comprimido como si fuera una carpeta.

Baseline afectada: REQ-KEY-03 (Enter), REQ-KEY-04 (Backspace), REQ-PAN-02/08 (ruta),
REQ-OP-01 a 06 (operaciones) y REQ-PER-01 (rutas guardadas).

### Hechos verificados del JDK (2026-12-11, JDK 25.0.5)

Prueba con `FileSystems.newFileSystem(zip, env)` (proveedor `zipfs` del JDK) sobre ZIP generados
con nombres `año/`, `año/canción.txt` y `Ñandú.md`:

| Caso | Resultado |
|------|-----------|
| ZIP con nombres en **CP850** (sin la marca UTF-8), abierto con la configuración por defecto | `ZipException: invalid CEN header (bad entry name)`: **no abre** |
| El mismo ZIP con `encoding=Cp850` | Nombres correctos (`Ñandú.md`, `año/canción.txt`) |
| ZIP con nombres **UTF-8** (marca EFS), abierto por defecto | Nombres correctos |
| ZIP UTF-8 abierto con `encoding=Cp850` | Nombres dañados (`├æand├║.md`): **`zipfs` usa una sola codificación para todo el archivo e ignora la marca UTF-8 de cada entrada** |
| Archivo de texto renombrado a `.zip` | `ZipException: zip END header not found` |
| Página de códigos OEM desde Java | No está disponible: `sun.jnu.encoding` y `native.encoding` informan la ANSI (`Cp1252`), no la OEM (850) |

## Requisitos

### Entrar y salir

- **REQ-003-01 — Entrar.** Enter o doble clic sobre un archivo `.zip` o `.jar` (sin distinguir
  mayúsculas) lo abre como una carpeta, en el mismo panel, usando el `FileSystem` ZIP del JDK.
  No se usan librerías externas (ADR-0003). Otras extensiones basadas en ZIP (`.docx`, `.xlsx`,
  `.apk`, `.war`…) **no** cambian: siguen abriéndose con su aplicación.
- **REQ-003-01a — Abrir con Windows.** **Shift+Enter** sobre un `.zip` o `.jar` no entra: lo abre
  con la asociación de Windows (p. ej. el Explorador o 7-Zip), según REQ-002-09 de la spec 002.
- **REQ-003-02 — Ruta mostrada.** El campo de ruta muestra la ruta del comprimido seguida de la
  ruta interna, con separador `\` y una `\` al final. Por ejemplo:
  - `C:\datos\archivo.zip\` en la raíz;
  - `C:\datos\archivo.zip\carpeta\sub\` en una subcarpeta.

  El selector de unidad muestra la unidad donde está el comprimido.
- **REQ-003-03 — Listado.** Dentro del comprimido, el panel funciona como en una carpeta normal:
  - Las mismas columnas. El tamaño es el **descomprimido** y la fecha es la de la entrada.
  - Las carpetas van primero, entre corchetes, con la fila `..`.
  - Orden por columna, marcas (Insert/Espacio) y línea de estado (REQ-PAN-03 a 06).
  - Las carpetas implícitas (que solo existen como prefijo de otras entradas, sin entrada propia) también se muestran.
- **REQ-003-04 — Salir.** En la raíz del comprimido, `..` (Enter) y Backspace vuelven a la
  carpeta que lo contiene, **con el cursor sobre el comprimido**. En una subcarpeta interna
  suben un nivel dentro del comprimido.
- **REQ-003-05 — Refrescar.** Ctrl+R vuelve a leer el comprimido desde el disco, conservando la
  carpeta interna si todavía existe (si no, va a la raíz). Si el comprimido ya no existe, vuelve
  a la carpeta existente más cercana.
- **REQ-003-06 — Bloqueo del archivo.** Al salir del comprimido, o al navegar a otro lugar desde
  el selector de unidad o el campo de ruta, el comprimido se cierra: el archivo **no queda
  bloqueado** y puede moverse o borrarse desde el otro panel. Mientras un panel está dentro, se
  acepta que Windows lo bloquee: borrarlo desde el otro panel muestra el error legible de "en uso".

### Nombres con ñ y tildes

- **REQ-003-07 — Codificación de nombres.**
  - El comprimido se abre primero en **UTF-8**.
  - Si los nombres no son UTF-8 válido, se reabre con la **codificación alternativa** configurada
    en la clave `zip.fallbackEncoding` del `.properties`. Por defecto es **`Cp850`**, la página de
    códigos OEM de Windows en español y el formato de las herramientas antiguas y de muchos ZIP
    sin la marca UTF-8.
  - Así, un ZIP con `año/canción.txt` se ve correctamente en ambos casos.
  - **No hay detección automática** de la página de códigos del equipo.
- **REQ-003-07a — Configuración de la codificación.**
  - La clave admite cualquier nombre de `Charset` del JDK (p. ej. `Cp437`, `Cp852`, `windows-1252`).
  - Un valor ausente, vacío o que el JDK no reconoce equivale a `Cp850`, sin error.
  - La clave se conserva al guardar la configuración (REQ-PER-01).
  - Si con la codificación alternativa el comprimido tampoco se puede abrir, se aplica REQ-003-11.
- **REQ-003-08 — Limitación declarada.** Un ZIP que mezcla entradas UTF-8 y OEM se muestra con
  una sola codificación (es una limitación de `zipfs`). Algunos nombres pueden verse mal, pero la
  navegación no falla.

### Solo lectura

- **REQ-003-09 — Operaciones no disponibles.** Mientras el **panel activo** está dentro de un
  comprimido:
  - F5, F6, F7 y F8 (y Supr) muestran el mensaje **"No disponible dentro de archivos comprimidos."**
    y no hacen nada más.
  - F3, F4 y Enter sobre un archivo interno muestran el mismo mensaje.
- **REQ-003-10 — Destino comprimido.** Si el panel **opuesto** está dentro de un comprimido, F5 y
  F6 muestran el mismo mensaje en lugar de pedir confirmación (no se puede escribir en el comprimido).

### Errores

- **REQ-003-11 — Comprimido dañado o que no es ZIP.** Se muestra "No se puede abrir el archivo
  comprimido: está dañado o no es un ZIP válido", junto con el nombre. El panel se queda en la
  carpeta donde estaba y la app no se cierra.
- **REQ-003-12 — Comprimidos con contraseña.** En el formato ZIP los nombres no se cifran, así que
  el contenido **se puede listar** igual que cualquier otro. Como esta spec no lee el contenido de
  las entradas, no se requiere más. Si el listado fallara, se aplica REQ-003-11 con el mensaje
  "… está protegido o usa un formato no admitido".
- **REQ-003-13 — Sin congelar la UI.** Abrir un comprimido grande (≥ 100 000 entradas o ≥ 1 GB)
  se hace fuera del hilo de JavaFX. Mientras tanto, el panel muestra "Abriendo…" y la app sigue
  respondiendo (el otro panel se puede usar).

### Persistencia

- **REQ-003-14 —** Si la app se cierra con un panel dentro de un comprimido, se guarda la
  **carpeta que contiene el comprimido** (REQ-PER-01). Al volver a abrir, el panel arranca ahí.

### Marcas y campo de ruta

- **REQ-003-15 — Marcas.** Dentro del comprimido se puede marcar (Insert, Espacio y, con la spec
  004, por grupos), y la línea de estado lo refleja. Con F5, F6 y F8 se aplica REQ-003-09.
- **REQ-003-16 — Rutas internas escritas a mano.** Escribir en el campo de ruta una ruta dentro de
  un comprimido (`C:\t\x.zip\año`) **no** se admite en esta spec: se comporta como hoy, con el
  mensaje "La ruta no existe" (REQ-PAN-08).

### Cambios respecto a la baseline

| Requisito baseline | Cambio | Nota |
|--------------------|--------|------|
| REQ-KEY-03 | modifica | Enter sobre `.zip`/`.jar` entra; Enter sobre un archivo interno muestra el mensaje de "no disponible" |
| REQ-KEY-04 | modifica | Backspace en la raíz del comprimido sale con el cursor sobre él |
| REQ-KEY-06 | modifica | Ctrl+R vuelve a leer el comprimido |
| REQ-PAN-08 | modifica | La ruta muestra `archivo.zip\interna\` |
| REQ-OP-01 a 06, REQ-EXT-01/02 | modifica | Bloqueados dentro de un comprimido (REQ-003-09/10) |
| REQ-PER-01, REQ-PER-02 | modifica | Se guarda la carpeta contenedora; clave nueva `zip.fallbackEncoding` |
| Tabla REQ-KEY (sección 2) | agrega | Shift+Enter sobre `.zip`/`.jar` = abrir con Windows (definido en la spec 002) |

## Criterios de aceptación

Recursos de prueba (generados en las pruebas con `@TempDir`):
- `utf8.zip` y `cp850.zip`, con `año/canción.txt` y `Ñandú.md`;
- `vacio.zip` (ZIP válido sin entradas);
- `implicitas.zip`, con la entrada `a/b/c.txt` y sin entradas propias para `a/` y `a/b/`;
- `corrupto.zip` (texto plano);
- `con-clave.zip` (creado con 7-Zip, ZipCrypto), solo para la prueba manual.

| ID | Req. | Dado / Cuando / Entonces | Verificación |
|----|------|--------------------------|--------------|
| CA-01 | 01, 03 | **Dado** `utf8.zip`, **cuando** se lista su raíz, **entonces** aparecen `..`, `[año]` y `Ñandú.md` (tamaño descomprimido) | JUnit (listado sin JavaFX) + Manual |
| CA-02 | 07 | **Dado** `cp850.zip`, **cuando** se abre, **entonces** los nombres son `año`, `canción.txt` y `Ñandú.md`, sin errores | JUnit |
| CA-03 | 03 | **Dado** `implicitas.zip`, **entonces** se puede navegar por `a` → `b` → `c.txt` | JUnit |
| CA-04 | 02 | **Dentro de** `C:\t\x.zip`, carpeta `año`, **entonces** el campo de ruta muestra `C:\t\x.zip\año\` | Manual (y JUnit del formateo de la ruta) |
| CA-05 | 04 | **En** la raíz de `x.zip`, **cuando** se pulsa Backspace, **entonces** se vuelve a `C:\t` con el cursor sobre `x.zip`; **y** desde `año` se vuelve a la raíz del comprimido | Manual |
| CA-06 | 06 | **Cuando** se entra y se sale de `x.zip` y se borra con F8 desde el mismo panel, **entonces** el borrado funciona (no queda bloqueado) | Manual (+ JUnit: el `FileSystem` queda cerrado) |
| CA-07 | 09 | **Dentro de** un comprimido, **cuando** se pulsan F5, F6, F7, F8, Supr, F3, F4 y Enter sobre un archivo, **entonces** cada uno muestra "No disponible dentro de archivos comprimidos." y nada cambia en el disco | Manual |
| CA-08 | 10 | **Con** el panel opuesto dentro de un comprimido, **cuando** se pulsa F5 en una carpeta normal, **entonces** aparece el mensaje y no se pide confirmación | Manual |
| CA-09 | 11 | **Dados** `corrupto.zip` y `vacio.zip`, **cuando** se pulsa Enter, **entonces** el primero muestra el mensaje de dañado y el panel no cambia; el segundo se abre y solo muestra `..` | JUnit (excepción traducida) + Manual |
| CA-10 | 12 | **Dado** `con-clave.zip`, **cuando** se pulsa Enter, **entonces** se listan sus nombres sin pedir contraseña | Manual |
| CA-11 | 13 | **Dado** un ZIP con 100 000 entradas, **cuando** se pulsa Enter, **entonces** aparece "Abriendo…" y el otro panel responde mientras tanto | Manual |
| CA-12 | 14 | **Cuando** se cierra la app dentro de `x.zip\año`, **entonces** `.iskay.properties` guarda `C:\t` | Manual |
| CA-13 | 01 | **Cuando** se pulsa Enter sobre un `.jar` válido, **entonces** se ven `META-INF` y los paquetes; **y** un `.xlsx` se sigue abriendo con Excel | Manual |
| CA-14 | 01a | **Cuando** se pulsa Shift+Enter sobre `x.zip`, **entonces** se abre con la aplicación de Windows y el panel no cambia | Manual |
| CA-15 | 07a | **Dados** un ZIP creado con nombres en `Cp437` y `zip.fallbackEncoding=Cp437`, **cuando** se abre, **entonces** los nombres se ven bien; **y** con la clave ausente o con `no-existe` se usa `Cp850` sin error | JUnit |
| CA-16 | 07a | **Cuando** se cargan y guardan los ajustes con `zip.fallbackEncoding=Cp437`, **entonces** la clave se conserva | JUnit (`SettingsStoreTest`) |
| CA-17 | 15 | **Dentro de** `utf8.zip`, **cuando** se marca `Ñandú.md` con Espacio, **entonces** se ve marcado y la línea de estado lo cuenta | Manual |
| CA-18 | 16 | **Cuando** se escribe `C:\t\x.zip\año` en el campo de ruta y se pulsa Enter, **entonces** aparece "La ruta no existe" y el panel no cambia | Manual |

## Fuera de alcance

Queda para una spec futura:
- Copiar desde o hacia el comprimido con F5, mover, crear o borrar dentro de él.
- F3/F4 y Enter sobre archivos internos (extraer a una carpeta temporal y abrir).
- Comprimidos dentro de comprimidos (Enter sobre un `.zip` interno muestra el mensaje de "no disponible").
- Otros formatos (`.7z`, `.rar`, `.tar.gz`), que requieren librerías (ADR-0003).
- Pedir la contraseña y descifrar el contenido.
- Escribir a mano una ruta dentro de un comprimido en el campo de ruta (REQ-003-16).
- Detectar automáticamente la página de códigos OEM del equipo.
- Protección contra rutas maliciosas (*zip slip*: entradas con `..\` o rutas absolutas). No aplica
  mientras no se extraiga nada, pero **será obligatoria** en la spec de copiar desde un ZIP.

## Decisiones (preguntas cerradas)

1. **Codificación OEM:** configurable en `zip.fallbackEncoding`, por defecto `Cp850`, **sin
   detección automática**. *Decisión del usuario.* → REQ-003-07 y 07a.
2. **Shift+Enter** abre el comprimido con Windows; Enter entra en él. *Decisión del usuario*
   (spec 002, REQ-002-09). → REQ-003-01a.
3. **Requisitos adicionales propuestos** (no bloquear el archivo al salir, destino comprimido
   bloqueado, "Abriendo…" en archivos grandes, guardar la carpeta contenedora): **aceptados
   todos** por el usuario. → REQ-003-06, 10, 13 y 14.
4. **Marcar dentro del comprimido:** se permite. *Se adoptó la recomendación; el usuario no
   indicó otra cosa.* → REQ-003-15.
5. **Rutas internas escritas a mano en el campo de ruta:** quedan fuera de esta spec. *Se eligió
   la variante más acotada de la recomendación* (que era condicional al costo), para que la spec
   aprobada no tenga alcance ambiguo. → REQ-003-16; se puede proponer en una spec futura.
