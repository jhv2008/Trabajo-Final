# Tienda de Zapatillas — versión corregida (código fuente + generador EXE)

Esta entrega parte del generador **Tienda_Zapatillas_Generador_EXE_Corregido_v2.zip** que ya produjo el EXE en tu Windows. Se conserva JavaFX, Maven y H2. No contiene ni sobrescribe automáticamente tu base de datos personal.

## Cambios realizados

1. **Ventas atómicas.** `VentaRepository.registrarVentaConCarrito()` registra cabecera y detalles, revisa existencias actuales, descuenta stock y borra solo el carrito del usuario y cliente que realiza la venta, en una misma transacción H2. Si falla cualquiera de esas operaciones, se revierte todo (rollback).
2. **Stock y carrito.** La interfaz impide cantidades cero, negativas, decimales o que exceden las existencias. Si agregas dos veces un modelo al carrito, acumula cantidades sin permitir superar el stock. El stock se vuelve a verificar al registrar la venta.
3. **Comprobantes.** Corrige el cálculo de cantidad × precio unitario, usa número y serie asociados al registro de venta y no intenta imprimir automáticamente. El comprobante es **interno de demostración, no tributario**, sin datos de emisor ficticios presentados como reales. Puedes exportar PDF o imprimir manualmente desde el visor.
4. **Clientes.** Se agregó la pantalla `main_cliente.fxml` y `ClienteController`. Permite registrar, buscar en la tabla, editar y eliminar cuando no existan referencias a ventas. La venta también permite registrar clientes manualmente (sin depender de RENIEC ni de internet).
5. **Perfiles.** Root y Administrador tienen acceso a inventario, clientes, ventas y reporte. Reporte solo puede ver el reporte diario (además del cierre de sesión y cambio de clave). El menú ya no apunta a una pantalla que no exista.
6. **Usuarios y contraseñas.** Se migran contraseñas legadas a PBKDF2-HMAC-SHA256 con salt y se verifica que el usuario esté ACTIVO. Se añadió `Mi cuenta > Cambiar contraseña` (mínimo 10 caracteres). Se conservan las claves existentes, no se restablecen.
7. **Validaciones.** Mensajes visibles cuando falla el guardado, borrado o consulta; confirma antes de eliminar productos/clientes; validación numérica en el formulario del inventario y en ventas.
8. **Tallas.** Campo `talla` nuevo en la tabla `producto`, el formulario, la lista y el detalle de la venta. El stock se almacena por registro de modelo/marca/talla. Los artículos antiguos reciben una talla temporal `Sin especificar`, y debes editarla en el inventario cuando corresponda.
9. **Reportes.** Nueva ventana de reporte diario (fecha, total de ingresos y detalle de ventas), también disponible para el perfil Reporte.
10. **Pruebas automatizadas.** `PasswordUtilTest`, `ItemComprobanteTest` y `VentaAtomicaTest` validan los hashes, los cálculos y la transacción H2 para ventas y rollback.

## Antes de empezar

**Haz un respaldo con la aplicación y DBeaver cerrados**:

- Base de EXE: `%LOCALAPPDATA%\TiendaZapatillas\data\tienda_zapatillas.mv.db`
- Base del proyecto IntelliJ: carpeta `SysVentas\data`, si allí tienes registros.

Al iniciarse el EXE de esta versión, si encuentra la base en AppData, crea automáticamente `respaldo_antes_de_correcciones.mv.db` (solo la primera vez). Este respaldo no reemplaza la recomendación de hacer una copia externa por tu cuenta.

Las modificaciones de la tabla `usuario` y el agregado de `producto.talla` son **migraciones automáticas** que preservan los registros existentes. No borres la base para "forzar" una actualización.

## Cómo abrir en IntelliJ

Abre la carpeta `SysVentas`, selecciona JDK 21 o superior y deja que Maven cargue sus dependencias. Ejecuta la aplicación desde IntelliJ para probar los formularios.

## Cómo crear el EXE en Windows

1. Cierra la tienda y desconecta la base H2 desde DBeaver.
2. Extrae este ZIP en una carpeta NUEVA (no sobreescribas tu generador anterior).
3. Ejecuta `CREAR_EXE_WINDOWS.cmd` dentro de `Tienda_Zapatillas_Generador_EXE_Windows`.
4. Maven compila y **ejecuta las pruebas**. Si una prueba falla, el generador se detiene (es deliberado, para no empaquetar una versión defectuosa).
5. Si todo termina correctamente, abre `SALIDA_EXE\TiendaZapatillas\TiendaZapatillas.exe`.
6. Copia la carpeta completa `TiendaZapatillas` cuando quieras trasladarla, no solo el ejecutable.

Si Windows no detecta Java, abre CMD en esta carpeta y configura la ruta real de tu JDK (la de ASUSMAC que usaste antes), por ejemplo:

```
set "JAVA_HOME=C:\Users\ASUSMAC\.jdks\openjdk-26"
set "PATH=%JAVA_HOME%\bin;%PATH%"
CREAR_EXE_WINDOWS.cmd
```

## Prueba funcional sugerida

- [ ] Iniciar sesión con la cuenta habitual.
- [ ] Ir a **Mi cuenta > Cambiar contraseña** y elegir una contraseña distinta a la inicial si todavía es la de demostración.
- [ ] Crear "Runner Prueba" talla 38, 5 pares, precio S/100.
- [ ] Probar que no permite crear el mismo modelo, marca y talla duplicados.
- [ ] Registrar un cliente de prueba con datos ficticios de 8 dígitos y dirección.
- [ ] Agregar 2 pares al carrito y confirmar: total S/200; stock final 3.
- [ ] Verificar el comprobante; su subtotal debe ser S/200 (no S/400).
- [ ] Consultar el reporte de la fecha actual y comprobar el total de la venta.
- [ ] Probar una venta de 4 pares cuando el stock restante sea 3: debe rechazarla sin guardar una venta nueva.
- [ ] Cerrar y abrir la aplicación; comprobar persistencia en la H2 del EXE.
- [ ] Exportar a PDF; imprimir únicamente si existe una impresora configurada.
- [ ] Entrar con perfil Reporte si cuentas con un usuario con ese perfil y revisar que no pueda abrir ventas o inventario.

## Alcance y limitaciones

- Este es un **sistema académico**. Los comprobantes no están integrados con SUNAT ni sustituyen documentos fiscales oficiales.
- Las tallas anteriores deben ser completadas manualmente; el sistema no puede deducirlas de los registros anteriores.
- No se incluye administración avanzada de múltiples sucursales ni compras automatizadas.
- Se verificó el código fuente de las correcciones, se comprobó el XML de las vistas y se ejecutó una prueba independiente de PBKDF2 con Java 21. **No fue posible compilar todo con Maven en este entorno**, porque el acceso a Maven Central está bloqueado. La prueba completa de interfaz y base H2 debe hacerse en tu Windows; el generador está configurado para ejecutar los tests antes del empaquetado.

## Si aparece un error

No reemplaces ni elimines los archivos `.mv.db`. Conserva la versión original del EXE y comparte las últimas líneas de la consola `CREAR_EXE_WINDOWS.cmd` para una corrección dirigida.
