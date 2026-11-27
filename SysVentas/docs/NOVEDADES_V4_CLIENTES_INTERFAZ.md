# Tienda de Zapatillas — versión 4 (clientes e interfaz)

**Esta entrega actualiza la V3 corregida.** Mantiene JavaFX, Maven, H2, ventas con transacciones, inventario y el generador EXE. Se conservan las funciones anteriores.

## Qué cambió

- **Gestión de clientes:** escribe DNI (8 dígitos), pulsa **Enter** o **Consultar**. Primero se buscan datos en la base H2 local; si ese cliente está registrado, se rellenan el **nombre y la dirección** automáticamente. Si no está en H2, se intenta obtener el **nombre y apellidos** con la consulta de Internet que incluía el proyecto. Esa consulta externa **no ofrece dirección**: el usuario debe introducirla. Si la web está fuera de servicio, puede registrar manualmente.
- RUC de 11 dígitos: se consulta en H2 y, si no existe, se registra manualmente. No se hace consulta de RUC en la web de DNI.
- **Editar clientes:** selecciona una fila → Editar seleccionado → cambia nombre/dirección → Actualizar. No se modifica el DNI, que es la clave del registro.
- **Eliminar clientes:** selecciona una fila → Eliminar seleccionado → confirma. Si tiene ventas o carritos relacionados, la base impide eliminarlo.
- **Zapatillas:** se añadieron botones visibles **Editar selección** y **Eliminar selección**, además de las opciones anteriores en la tabla.
- **Ventas:** Enter en Buscar DNI consulta el cliente; se reorganizaron los formularios y textos, evitando las columnas excesivamente estrechas; el botón Add pasó a 'Guardar cliente' o 'Agregar al carrito'.
- **Estilos:** tamaños de campos, mensajes, alineación, botones y columnas más legibles en Clientes, Productos y Ventas.

## Antes de ejecutar

1. Guarda copia de `tienda_zapatillas.mv.db` y del generador V3; cierra la tienda y DBeaver antes de copiar la base.
2. Extrae este ZIP en **otra carpeta**.
3. Abre `SysVentas` desde IntelliJ; usa el mismo JDK 21+ que ya tienes y deja que Maven resuelva dependencias.
4. Prueba las pantallas **Clientes**, **Productos** y **Ventas**. La consulta externa necesita Internet y depende de un proveedor que puede cambiar o bloquear el acceso.
5. Ejecuta `CREAR_EXE_WINDOWS.cmd` desde la carpeta del generador para crear el nuevo `SALIDA_EXE\TiendaZapatillas\TiendaZapatillas.exe`. El generador ejecutará las pruebas antes de empaquetar.

## Pruebas manuales recomendadas

- [ ] Cliente ya almacenado: ingresar su DNI + Enter debe rellenar nombre y dirección desde H2.
- [ ] DNI nuevo: Enter intenta autocompletar nombre; completar dirección manualmente y Guardar.
- [ ] Sin Internet: ingresar datos manualmente sin bloquear la interfaz.
- [ ] Seleccionar cliente, editar su dirección y Actualizar; cerrar/reabrir y confirmar persistencia.
- [ ] Eliminar cliente sin ventas: debe pedir confirmación y desaparecer de la tabla.
- [ ] Eliminar cliente con ventas: debe mostrar error y conservarlo.
- [ ] Inventario: seleccionar una zapatilla y probar Editar selección / Eliminar selección.
- [ ] Ventas: comprobar que nombres, botones, importes y tabla sean legibles; registrar venta y verificar stock.

## Consideraciones

- La consulta externa al DNI utiliza la integración anterior basada en un sitio externo no oficial. **No está garantizada su disponibilidad**, y no consulta ni infiere direcciones domiciliarias.
- La compilación JavaFX completa **no se pudo probar aquí**, por falta de acceso a las dependencias Maven. Se comprobó estructura XML y conexión de acciones y campos FXML, pero las pruebas completas se realizan en Windows.
- **No se modificó el esquema H2**, ni se incluyen datos personales ni archivos `.mv.db` en este ZIP. Conserva tu base en AppData, no la reemplaces.
- No ejecutamos el EXE de Windows en este entorno; todavía debes generarlo a partir del código V4.
