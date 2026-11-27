# Tienda de Zapatillas – Sistema de Ventas

Aplicación de escritorio JavaFX con persistencia H2, JDBC, HikariCP y arquitectura por capas.

## Inicio rápido
- JDK 21.
- Ejecutar `./mvnw javafx:run` (Windows: `mvnw.cmd javafx:run`).
- Acceso de demostración: `admin` / `admin123`.

La aplicación crea/actualiza el esquema al iniciar usando `src/main/resources/schema_sv.sql` y guarda la base en `data/tienda_zapatillas.mv.db`.

## Conexión DBeaver
Use H2 Embedded, controlador H2 2.4.x, usuario `sa`, contraseña vacía y la URL `jdbc:h2:file:/RUTA/ABSOLUTA/SysVentas/data/tienda_zapatillas;AUTO_SERVER=TRUE`. Debe ser la misma ruta del archivo utilizado por la aplicación.

## Documentación
- `docs/Manual_Usuario_Tienda_Zapatillas.pdf`: manual didáctico.
- `docs/ENTREGA_PROYECTO.md`: caso, requerimientos, arquitectura y conexión.
- `docs/DIAGRAMA_ER.md`: diagrama ER de referencia.
- `src/main/resources/schema_sv.sql`: DDL para importar como modelo físico en SQL Power Architect.
- `package-win.ps1`: genera instalador EXE desde Windows con JDK 21 y WiX.

## GitHub
No subir archivos locales de base de datos ni `target/`. Si el repositorio es privado, agregar como colaborador a `dmamanipar`.
