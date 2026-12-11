# Iskay Commander

[![Licencia: Apache 2.0](https://img.shields.io/badge/licencia-Apache%202.0-blue.svg)](LICENSE)

> **Iskay** significa "dos" en quechua, por sus dos paneles.

Administrador de archivos de dos paneles al estilo Total Commander / Norton Commander,
hecho con Java 25 y JavaFX 25. Plataforma objetivo: Windows.

## Descargar

Los JAR listos para usar están en la página de
[Releases](https://github.com/diegosilval/iskay-commander/releases) del repositorio,
con el nombre `iskay-X.Y.Z-windows.jar`. Requieren **Java 25** (JRE o JDK) en Windows;
JavaFX ya viene incluido:

```bash
java -jar iskay-X.Y.Z-windows.jar
```

Cada versión que llega a `main` se publica automáticamente
(ver [ADR-0005](docs/decisions/0005-release-automatico-desde-main.md)).

## Compilar desde el código

### Requisitos

- JDK 25
- Maven 3.9+

Las dependencias (OpenJFX y JUnit 5) las descarga Maven.

### Compilar

```bash
mvn package
```

Este comando compila, ejecuta las pruebas y genera `target/iskay-1.0.0.jar`, un JAR
ejecutable que ya incluye JavaFX.

## Ejecutar

```bash
mvn javafx:run
# o bien
java -jar target/iskay-1.0.0.jar
```

Opcionalmente puedes indicar las carpetas iniciales de los paneles izquierdo y derecho:

```bash
java -jar target/iskay-1.0.0.jar C:\proyectos D:\respaldo
```

> La clase main del JAR es `com.iskay.app.Launcher`, que no extiende `Application`.
> Así se evita el error "JavaFX runtime components are missing". Al arrancar desde el JAR,
> JavaFX muestra el aviso "Unsupported JavaFX configuration"; es inofensivo.

## Atajos de teclado

| Tecla               | Acción                                                         |
|---------------------|----------------------------------------------------------------|
| Tab                 | Cambiar de panel activo                                        |
| ↑ / ↓               | Mover el cursor                                                |
| Enter / doble clic  | Entrar a la carpeta, o abrir el archivo con su aplicación      |
| Backspace           | Subir a la carpeta padre                                       |
| Insert / Espacio    | Marcar o desmarcar el archivo y bajar el cursor                |
| Ctrl+R              | Refrescar el panel                                             |
| F3                  | Ver el archivo (Notepad)                                       |
| F4                  | Editar el archivo (Notepad)                                    |
| F5                  | Copiar los marcados (o el del cursor) al otro panel            |
| F6                  | Mover los marcados (o el del cursor) al otro panel             |
| F7                  | Crear una carpeta nueva                                        |
| F8 / Supr           | Borrar (pide confirmación; las carpetas se borran con su contenido) |
| F10                 | Salir                                                          |

En el campo de ruta, Enter navega a la ruta escrita y Esc la descarta.
Para cambiar el orden, haz clic en el encabezado de una columna. `..` y las carpetas
siempre quedan arriba.

Si el archivo de destino ya existe al copiar o mover, la app pregunta:
**Sobrescribir / Omitir / Sobrescribir todos / Cancelar**.
Las operaciones largas muestran un diálogo de progreso con un botón Cancelar.

## Configuración

Al cerrar, la app guarda en `%USERPROFILE%\.iskay.properties` la carpeta de cada panel
y el tamaño y la posición de la ventana. Al abrir, los restaura.

Si vienes de la versión anterior del proyecto, con otro nombre, la primera vez que se abre Iskay Commander
se copia automáticamente tu configuración anterior al archivo nuevo. El archivo anterior no se
modifica y puedes borrarlo. Ver [ADR-0004](docs/decisions/0004-renombrar-a-iskay-commander.md).

En ese mismo archivo puedes cambiar los programas de F3 y F4:

```properties
viewer=notepad.exe
editor=C:\\Program Files\\Notepad++\\notepad++.exe
```

Los valores por defecto están en `AppConfig`.

## Estructura

| Paquete | Contenido |
|---------|-----------|
| `app`   | `Launcher`, `IskayApp`, configuración (`AppConfig`, `Settings`, `SettingsStore`) |
| `ui`    | Paneles, ventana, atajos, diálogos y ejecución en segundo plano (`OperationRunner`, basado en `javafx.concurrent.Task`) |
| `model` | `FileEntry`, listado y orden de carpetas (sin JavaFX) |
| `ops`   | Copiar, mover, borrar, crear carpeta y abrir programas externos (sin JavaFX, con pruebas JUnit 5) |

## Licencia

Iskay Commander se distribuye bajo la [Apache License 2.0](LICENSE).
Copyright 2026 Diego Silva.

El JAR distribuido incluye OpenJFX, que tiene su propia licencia
(GPLv2 con Classpath Exception). Ver [NOTICE](NOTICE).
