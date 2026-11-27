# Tienda de Zapatillas (JavaFX + Maven + H2)

Proyecto basado en la primera plantilla POO2026-2-G4-dev-Sesion10, conservando su arquitectura, clases, controladores, servicios, repositorios, formularios, ventas y comprobantes.

## Abrir y ejecutar
1. Descomprime el ZIP y abre la carpeta `SysVentas` como proyecto Maven en IntelliJ IDEA.
2. Usa JDK 21 (JavaFX 21). Espera a que Maven descargue las dependencias.
3. Ejecuta la clase `pe.edu.upeu.sysventas.App` o la configuracion JavaFX del proyecto.
4. La base H2 se crea automaticamente en `SysVentas/data/tienda_zapatillas.mv.db` al iniciar desde la carpeta SysVentas. No necesita instalar SQLite ni MySQL.
5. Usuario de demostracion: `admin`; clave: `admin123`. Cambiala antes de usar el sistema con datos reales.

## Modulos conservados
- Inicio de sesion, perfiles y usuarios.
- Catalogo de zapatillas: productos, marcas, categorias, precios, stock y unidad de medida.
- Clientes, proveedores, compras, ventas, carrito y comprobantes PDF.
- Capas modelo, repositorio, servicio, controlador y vistas FXML.

## Datos iniciales
El esquema `src/main/resources/schema_sv.sql` crea las tablas y carga ejemplos de marcas, categorias y zapatillas. Los precios son datos ficticios para demostracion.

## Importante
El paquete Java original `pe.edu.upeu.sysventas` se mantiene intencionalmente para conservar todas las referencias internas y evitar romper los controladores FXML. La base anterior no se incluye para evitar mezclar productos ajenos a la tienda.


## Componentes recuperados de la plantilla original
- Configuraciones de IntelliJ IDEA (`.idea`).
- Maven Wrapper (`.mvn/wrapper`), `mvnw` y `mvnw.cmd`.
- Base de datos H2 original (`data/sysventas.mv.db`) y archivo de diagnóstico.
- Traducciones en español, inglés y francés en `language/` y también en `src/main/resources/language/`.
- Selector de idiomas de tres opciones, con persistencia en preferencias.
- Estilos de colores, controladores, servicios, repositorios, recursos, scripts SQL y documentación.

**Nota:** La base de datos de la plantilla original puede contener registros de ejemplo ajenos a zapatillas. Se conserva para no perder datos; revísala antes de usarla en una demostración.

**Ejecución:** abre la carpeta `SysVentas` como proyecto Maven con JDK 21 y ejecuta `mvnw.cmd javafx:run` desde esa carpeta en Windows. Se necesita conexión para descargar dependencias si no están en caché.

**Verificación:** se revisó el contenido y la integridad del ZIP, pero no se ejecutaron pruebas de compilación o de interfaz.
