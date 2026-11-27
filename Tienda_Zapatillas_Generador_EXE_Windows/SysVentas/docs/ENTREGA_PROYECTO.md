# Entrega académica – Sistema de Ventas Tienda de Zapatillas

## 1. Caso y requerimientos

**Caso:** una tienda de zapatillas necesita registrar y consultar su catálogo, organizar clientes y procesar ventas con persistencia de datos. El sistema de escritorio permite al usuario autorizado ingresar, administrar productos y registrar operaciones desde una interfaz JavaFX. La información se conserva en H2.

### Requerimientos funcionales
1. El sistema debe permitir iniciar sesión con usuario y contraseña.
2. Debe validar que los campos de acceso no estén vacíos y mostrar mensajes de resultado.
3. Debe permitir consultar, registrar, actualizar y eliminar productos desde el módulo correspondiente.
4. Debe relacionar productos con categoría, marca y unidad de medida.
5. Debe permitir registrar y consultar clientes para asociarlos a las ventas.
6. Debe permitir seleccionar productos y cantidades en el proceso de venta.
7. Debe guardar ventas y sus detalles en la base de datos.
8. Debe permitir consultar la información persistida al reiniciar la aplicación.

### Requerimientos no funcionales
- Interfaz de escritorio JavaFX.
- Persistencia local H2 compatible con inspección desde DBeaver.
- Separación de responsabilidades en Controller, Service y Repository.
- Consultas parametrizadas con `PreparedStatement`.
- Operaciones transaccionales para confirmar o revertir modificaciones.
- Código fuente administrable desde GitHub.

## 2. Arquitectura

- **Controller:** recibe eventos de JavaFX y coordina la vista.
- **Service:** aplica reglas de negocio y valida operaciones.
- **Repository:** ejecuta consultas SQL y convierte filas en entidades.
- **Model:** representa Usuario, Producto, Cliente, Venta y demás entidades.
- **DatabaseConfig:** configura HikariCP y la conexión H2.

## 3. Base de datos y SQL Power Architect

El modelo relacional se encuentra en `src/main/resources/schema_sv.sql`. En SQL Power Architect, cree un proyecto nuevo, configure el motor H2 (o Generic JDBC), importe/ejecute el DDL como modelo físico y revise las relaciones FK. Guarde el proyecto de Architect en esta carpeta como `docs/modelo_tienda_zapatillas.architect` desde la propia aplicación. El archivo SQL es la fuente ejecutable del esquema y contiene las tablas, claves y datos iniciales.

### Conexión H2 en la aplicación
`src/main/resources/application.properties` usa:

```properties
db.url=jdbc:h2:file:./data/tienda_zapatillas;AUTO_SERVER=TRUE
db.username=sa
db.password=
db.ddl.auto=true
db.ddl.script=schema_sv.sql
```

La primera ejecución crea las tablas y carga datos de demostración. La cuenta inicial es `admin` / `admin123`.

### Conexión desde DBeaver
1. Crear conexión nueva → H2 (Embedded).
2. Seleccionar el controlador H2 2.4.x.
3. URL JDBC: `jdbc:h2:file:/RUTA/ABSOLUTA/AL/PROYECTO/SysVentas/data/tienda_zapatillas;AUTO_SERVER=TRUE`. Sustituir la ruta por la ubicación real del proyecto.
4. Usuario `sa`; contraseña vacía.
5. Probar conexión y abrir el navegador de tablas.

No crear una base nueva con otro nombre: debe apuntar al mismo archivo `tienda_zapatillas`.

## 4. Investigación adicional

El proyecto aplica consultas parametrizadas mediante `PreparedStatement`. Esto separa los valores del texto SQL y reduce el riesgo de inyección SQL. También usa transacciones JDBC (`commit` y `rollback`): si una operación falla, se revierte para evitar dejar datos parcialmente guardados. HikariCP administra un conjunto pequeño de conexiones reutilizables.

**Nota de seguridad:** las credenciales `admin/admin123` se conservan por solicitud para la demostración académica. La contraseña de demostración está almacenada en texto plano en este proyecto; no debe reutilizarse en un sistema real.

## 5. Compilar y ejecutar

Requisito: JDK 21. Desde la carpeta `SysVentas`:

```bash
./mvnw clean javafx:run
```

En Windows:

```powershell
.\mvnw.cmd clean javafx:run
```

Para generar un JAR de dependencias incluidas, usar el empaquetado configurado en Maven si se agrega un plugin de ensamblado; en esta entrega se conserva JavaFX Maven Plugin para ejecutar y crear imagen de runtime con `jlink`. No se debe afirmar que un `.exe` está generado hasta compilarlo en Windows con `jpackage`.

## 6. GitHub

Crear un repositorio GitHub y subir la carpeta `SysVentas` completa, excluyendo `target/` y los archivos de base de datos locales. Si el repositorio es privado, agregar como colaborador al usuario `dmamanipar`.
