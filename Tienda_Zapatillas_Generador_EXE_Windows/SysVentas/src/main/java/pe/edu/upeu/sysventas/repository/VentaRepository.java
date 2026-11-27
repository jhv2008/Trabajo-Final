package pe.edu.upeu.sysventas.repository;

import pe.edu.upeu.sysventas.model.*;

import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VentaRepository extends AbstractJpaRepository<Venta, Long> {
    @Override protected String getTableName() { return "venta"; }
    @Override protected String getPkColumn()  { return "id_venta"; }

    @Override
    protected Venta mapRow(ResultSet rs) throws SQLException {
        // Construye cliente con nombre si la columna existe (viene del JOIN en findById)
        Cliente.ClienteBuilder cliBuilder = Cliente.builder().dniruc(rs.getString("dniruc"));
        try { cliBuilder.nombres(rs.getString("nombres")); } catch (SQLException ignored) {}
        try { cliBuilder.direccion(rs.getString("cliente_direccion")); } catch (SQLException ignored) {}
        try { cliBuilder.tipoDocumento(pe.edu.upeu.sysventas.enums.TipoDocumento.valueOf(
                rs.getString("cliente_tipo"))); } catch (SQLException | IllegalArgumentException ignored) {}

        Usuario usuario = new Usuario();
        usuario.setIdUsuario(rs.getLong("id_usuario"));
        return Venta.builder()
                .id(rs.getLong("id_venta"))
                .precioBase(rs.getDouble("precio_base"))
                .igv(rs.getDouble("igv"))
                .precioTotal(rs.getDouble("precio_total"))
                .dniruc(cliBuilder.build())
                .idUsuario(usuario)
                .numDoc(rs.getString("num_doc"))
                .fechaGener(rs.getTimestamp("fecha_gener")
                        .toInstant()
                        .atZone(ZoneId.systemDefault()) // O ZoneId.of("America/Lima"), etc.
                        .toLocalDate())
                .serie(rs.getString("serie")).tipoDoc(rs.getString("tipo_doc"))
                .build();
    }

    @Override
    protected Venta insert(Connection conn, Venta e) throws SQLException {
        long id = executeInsertGetKey(conn,
                "INSERT INTO venta(precio_base,igv,precio_total,dniruc,id_usuario,num_doc,fecha_gener,serie,tipo_doc) VALUES(?,?,?,?,?,?,?,?,?)",
                e.getPrecioBase(), e.getIgv(), e.getPrecioTotal(),
                e.getDniruc().getDniruc(), e.getIdUsuario().getIdUsuario(),
                e.getNumDoc(), e.getFechaGener(),
                e.getSerie(), e.getTipoDoc());
        e.setId(id);
        return e;
    }

    @Override
    protected Venta updateRow(Connection conn, Venta e) throws SQLException {
        executeUpdate(conn,
                "UPDATE venta SET precio_base=?,igv=?,precio_total=?,dniruc=?,id_usuario=?,num_doc=?,fecha_gener=?,serie=?,tipo_doc=? WHERE id_venta=?",
                e.getPrecioBase(), e.getIgv(), e.getPrecioTotal(),
                e.getDniruc().getDniruc(), e.getIdUsuario().getIdUsuario(),
                e.getNumDoc(), e.getFechaGener(),
                e.getSerie(), e.getTipoDoc(), e.getId());
        return e;
    }

    /**
     * findById con JOIN a cliente + eager-load de detalles.
     * Necesario para JasperReports y impresión ESC/POS.
     */
    @Override
    public Optional<Venta> findById(Long id) {
        Optional<Venta> opt = executeQueryOne(
                "SELECT v.*, c.nombres, c.direccion AS cliente_direccion, c.tipo_documento AS cliente_tipo FROM venta v " +
                "JOIN cliente c ON v.dniruc = c.dniruc WHERE v.id_venta = ?", id);
        opt.ifPresent(v -> v.setDetalleVenta(loadDetalles(id)));
        return opt;
    }

    private List<VentaDetalle> loadDetalles(Long idVenta) {
        List<VentaDetalle> detalles = new ArrayList<>();
        String sql = "SELECT vd.*, (p.nombre || ' - talla ' || COALESCE(p.talla, 'Sin especificar')) AS prod_nombre FROM venta_detalle vd " +
                     "JOIN producto p ON vd.id_producto = p.id_producto WHERE vd.id_venta = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idVenta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    detalles.add(VentaDetalle.builder()
                            .idVentaDetalle(rs.getLong("id_venta_detalle"))
                            .pu(rs.getDouble("pu")).cantidad(rs.getDouble("cantidad"))
                            .descuento(rs.getDouble("descuento")).subtotal(rs.getDouble("subtotal"))
                            .idProducto(Producto.builder().idProducto(rs.getLong("id_producto"))
                                    .nombre(rs.getString("prod_nombre")).build())
                            .build());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error cargando detalles de venta", e);
        }
        return detalles;
    }

    /**
     * Completes a sale in ONE transaction. All-or-nothing: sale, details, stock and cart.
     * Price is taken from the previously confirmed cart, quantities must be whole pairs.
     */
    public Venta registrarVentaConCarrito(Venta venta) {
        if (venta == null || venta.getDniruc() == null || venta.getIdUsuario() == null) {
            throw new IllegalArgumentException("Selecciona un cliente y vuelve a iniciar sesión.");
        }
        String clienteId = venta.getDniruc().getDniruc();
        Long usuarioId = venta.getIdUsuario().getIdUsuario();
        if (clienteId == null || usuarioId == null) throw new IllegalArgumentException("Cliente y usuario requeridos.");
        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try {
                List<VentaDetalle> detalles = new ArrayList<>();
                java.math.BigDecimal total = java.math.BigDecimal.ZERO;
                // Lock the cart rows being sold, avoiding concurrent use of the same cart.
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT vc.id_producto, vc.cantidad, vc.punitario FROM vent_carrito vc " +
                        "WHERE vc.dniruc=? AND vc.id_usuario=? ORDER BY vc.id_producto FOR UPDATE")) {
                    ps.setString(1, clienteId);
                    ps.setLong(2, usuarioId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            long productoId = rs.getLong("id_producto");
                            double cantidad = rs.getDouble("cantidad");
                            double precio = rs.getDouble("punitario");
                            if (!Double.isFinite(cantidad) || cantidad <= 0 || cantidad != Math.rint(cantidad)
                                    || !Double.isFinite(precio) || precio <= 0) {
                                throw new IllegalArgumentException("Cantidad o precio inválido en carrito.");
                            }
                            String nombre;
                            // Lock each product before confirming stock availability.
                            try (PreparedStatement item = conn.prepareStatement(
                                    "SELECT nombre, talla, stock FROM producto WHERE id_producto=? FOR UPDATE")) {
                                item.setLong(1, productoId);
                                try (ResultSet prod = item.executeQuery()) {
                                    if (!prod.next()) throw new IllegalArgumentException("Producto no encontrado: " + productoId);
                                    nombre = prod.getString("nombre") + " - talla " + prod.getString("talla");
                                    if (prod.getDouble("stock") < cantidad)
                                        throw new IllegalArgumentException("Stock insuficiente para " + nombre);
                                }
                            }
                            java.math.BigDecimal sub = java.math.BigDecimal.valueOf(precio)
                                    .multiply(java.math.BigDecimal.valueOf(cantidad))
                                    .setScale(2, java.math.RoundingMode.HALF_UP);
                            total = total.add(sub);
                            detalles.add(VentaDetalle.builder()
                                    .idProducto(Producto.builder().idProducto(productoId).nombre(nombre).build())
                                    .pu(precio).cantidad(cantidad).descuento(0.0).subtotal(sub.doubleValue()).build());
                        }
                    }
                }
                if (detalles.isEmpty()) throw new IllegalArgumentException("No hay productos en el carrito.");
                java.math.BigDecimal base = total.divide(new java.math.BigDecimal("1.18"), 2,
                        java.math.RoundingMode.HALF_UP);
                venta.setPrecioTotal(total.doubleValue());
                venta.setPrecioBase(base.doubleValue());
                venta.setIgv(total.subtract(base).doubleValue());
                venta.setFechaGener(LocalDate.now());
                venta.setSerie("B001");
                venta.setTipoDoc("BOLETA INTERNA");
                venta.setNumDoc("TEMPORAL");
                insert(conn, venta);
                venta.setNumDoc(String.format(java.util.Locale.ROOT, "%08d", venta.getId()));
                try (PreparedStatement updateNumero = conn.prepareStatement(
                        "UPDATE venta SET num_doc=? WHERE id_venta=?")) {
                    updateNumero.setString(1, venta.getNumDoc());
                    updateNumero.setLong(2, venta.getId());
                    updateNumero.executeUpdate();
                }
                for (VentaDetalle d : detalles) {
                    try (PreparedStatement stock = conn.prepareStatement(
                            "UPDATE producto SET stockold=stock, stock=stock-? WHERE id_producto=? AND stock>=?")) {
                        stock.setDouble(1, d.getCantidad());
                        stock.setLong(2, d.getIdProducto().getIdProducto());
                        stock.setDouble(3, d.getCantidad());
                        if (stock.executeUpdate() != 1) throw new IllegalArgumentException(
                                "Stock insuficiente para " + d.getIdProducto().getNombre());
                    }
                    try (PreparedStatement vd = conn.prepareStatement(
                            "INSERT INTO venta_detalle(pu,cantidad,descuento,subtotal,id_venta,id_producto) " +
                                    "VALUES(?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                        vd.setDouble(1, d.getPu());
                        vd.setDouble(2, d.getCantidad());
                        vd.setDouble(3, d.getDescuento());
                        vd.setDouble(4, d.getSubtotal());
                        vd.setLong(5, venta.getId());
                        vd.setLong(6, d.getIdProducto().getIdProducto());
                        vd.executeUpdate();
                        try (ResultSet generated = vd.getGeneratedKeys()) {
                            if (generated.next()) d.setIdVentaDetalle(generated.getLong(1));
                        }
                    }
                    d.setIdVenta(venta);
                }
                try (PreparedStatement delete = conn.prepareStatement(
                        "DELETE FROM vent_carrito WHERE dniruc=? AND id_usuario=?")) {
                    delete.setString(1, clienteId);
                    delete.setLong(2, usuarioId);
                    delete.executeUpdate();
                }
                venta.setDetalleVenta(detalles);
                conn.commit();
                return venta;
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof RuntimeException runtime) throw runtime;
                throw new RuntimeException("No se pudo registrar la venta", ex);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Error de base de datos al registrar venta", ex);
        }
    }
//aqui esta la consulta SQL
    public List<Venta> listarPorFecha(LocalDate fecha) {
        return executeQuery("SELECT v.*, c.nombres, c.direccion AS cliente_direccion, c.tipo_documento AS cliente_tipo FROM venta v JOIN cliente c ON c.dniruc=v.dniruc " +
                "WHERE v.fecha_gener=? ORDER BY v.id_venta DESC", fecha);
    }
}
//Profesor, para desarrollar los reportes investigamos cómo utilizar consultas SQL para recuperar las ventas de una fecha específica. Después, mediante Java, calculamos el total de ingresos y mostramos los resultados en una tabla de la interfaz.