package pe.edu.upeu.sysventas.config;


import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import pe.edu.upeu.sysventas.utils.PasswordUtil;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * Configuración de la base de datos H2 (embebida, en archivo o en memoria) con pool HikariCP.
 *
 * <p>Propiedades opcionales en {@code application.properties}:
 * <ul>
 *   <li>{@code db.url} (por defecto {@value #DEFAULT_URL})</li>
 *   <li>{@code db.username} (por defecto {@value #DEFAULT_USER})</li>
 *   <li>{@code db.password} (por defecto vacío)</li>
 *   <li>{@code db.ddl.auto} (por defecto {@code true})</li>
 *   <li>{@code db.ddl.script} (por defecto {@value #DEFAULT_SCRIPT})</li>
 * </ul>
 */
public final class DatabaseConfig {

    private static final Logger LOG = LoggerFactory.getLogger(DatabaseConfig.class);

    private static final String PROPERTIES_FILE = "application.properties";
    private static final String DEFAULT_URL = "jdbc:h2:file:./data/tienda_zapatillas";
    private static final String DEFAULT_USER = "sa";
    private static final String DEFAULT_SCRIPT = "schema_sv.sql";

    private static volatile HikariDataSource dataSource;

    private DatabaseConfig() {
    }

    /** Inicializa el pool y ejecuta el DDL una sola vez. */
    public static synchronized void init() {
        if (dataSource != null) {
            return;
        }
        Properties props = loadProperties();
        String url = props.getProperty("db.url", DEFAULT_URL);
        // Ejecutable de Windows: una base propia persistente, independiente del directorio de inicio.
        if (Boolean.getBoolean("tienda.zapatillas.exe")) {
            String local = System.getenv("LOCALAPPDATA");
            Path base = (local == null || local.isBlank())
                    ? Paths.get(System.getProperty("user.home"))
                    : Paths.get(local);
            Path dataDir = base.resolve("TiendaZapatillas").resolve("data");
            try {
                Files.createDirectories(dataDir);
            } catch (IOException ex) {
                throw new IllegalStateException("No se pudo crear carpeta H2: " + dataDir, ex);
            }
            // First launch of this upgraded EXE: back up the prior H2 file once.
            // Close DBeaver and old application before upgrading.
            Path origen = dataDir.resolve("tienda_zapatillas.mv.db");
            Path backup = dataDir.resolve("respaldo_antes_de_correcciones.mv.db");
            if (Files.exists(origen) && !Files.exists(backup)) {
                try { Files.copy(origen, backup); }
                catch (IOException ex) { throw new IllegalStateException("No se pudo respaldar la base H2", ex); }
            }
            url = "jdbc:h2:file:" + dataDir.resolve("tienda_zapatillas")
                    .toAbsolutePath().toString().replace('\\', '/') + ";AUTO_SERVER=TRUE";
        }

        HikariDataSource ds = createDataSource(url, props);
        try {
            if (Boolean.parseBoolean(props.getProperty("db.ddl.auto", "true"))
                    && !tableExists(ds, "PRODUCTO")) {
                // El script original contiene MERGE de ejemplos que sobreescribiría stock y precios.
                // Solo se usa para una base NUEVA. Una existente conserva todas sus modificaciones.
                runScript(ds, props.getProperty("db.ddl.script", DEFAULT_SCRIPT));
                adjustIdentityCounters(ds);
            }
            migrarContrasenas(ds);
            migrarTallas(ds);
        } catch (RuntimeException e) {
            ds.close();
            throw e;
        }
        dataSource = ds;
        LOG.info("H2 listo: {}", url);
    }

    public static DataSource getDataSource() {
        if (dataSource == null) {
            init();
        }
        return dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    /** Cierra el pool. Una base H2 en memoria se pierde al cerrar su última conexión. */
    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static boolean tableExists(DataSource ds, String tableName) {
        try (Connection conn = ds.getConnection();
             ResultSet rs = conn.getMetaData().getTables(null, "PUBLIC", tableName, null)) {
            return rs.next();
        } catch (SQLException ex) {
            throw new IllegalStateException("Error verificando tablas H2", ex);
        }
    }

    /** Después de los INSERT/MERGE iniciales, evita colisiones de ID en nuevos productos. */
    private static void adjustIdentityCounters(DataSource ds) {
        String[][] tables = {
                {"emisor", "id_emisor"}, {"perfil", "id_perfil"},
                {"proveedor", "id_proveedor"}, {"unid_medida", "id_unidad"},
                {"usuario", "id_usuario"}, {"comp_carrito", "id_compcarrito"},
                {"vent_carrito", "id_carrito"}, {"compra", "id_compra"},
                {"venta", "id_venta"}, {"marca", "id_marca"},
                {"categoria", "id_categoria"}, {"producto", "id_producto"},
                {"venta_detalle", "id_venta_detalle"}, {"compra_detalle", "id_compra_detalle"}
        };
        try (Connection conn = ds.getConnection(); Statement st = conn.createStatement()) {
            for (String[] item : tables) {
                long next;
                try (ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + item[1] +
                        "), 0) + 1 FROM " + item[0])) {
                    rs.next();
                    next = rs.getLong(1);
                }
                st.execute("ALTER TABLE " + item[0] + " ALTER COLUMN " + item[1]
                        + " RESTART WITH " + next);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron actualizar las secuencias H2", ex);
        }
    }

    /** Preserve old inventories, while allowing separate stock per shoe size. */
    private static void migrarTallas(DataSource ds) {
        try (Connection conn = ds.getConnection(); Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE producto ADD COLUMN IF NOT EXISTS talla VARCHAR(15) DEFAULT 'Sin especificar'");
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo ampliar el inventario con tallas", ex);
        }
    }

    /** Upgrade legacy H2 files safely; keeps users and their existing passwords usable. */
    private static void migrarContrasenas(DataSource ds) {
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE usuario ALTER COLUMN clave VARCHAR(255)");
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT id_usuario, clave FROM usuario");
                 ResultSet rs = ps.executeQuery()) {
                try (PreparedStatement upd = conn.prepareStatement("UPDATE usuario SET clave=? WHERE id_usuario=?")) {
                    while (rs.next()) {
                        String original = rs.getString("clave");
                        if (original != null && !PasswordUtil.isHashed(original)) {
                            upd.setString(1, PasswordUtil.hash(original));
                            upd.setLong(2, rs.getLong("id_usuario"));
                            upd.addBatch();
                        }
                    }
                    upd.executeBatch();
                }
            }
            conn.commit();
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo actualizar la seguridad de usuarios", ex);
        }
    }

    private static HikariDataSource createDataSource(String url, Properties props) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("TiendaZapatillasPool");
        config.setDriverClassName("org.h2.Driver");
        config.setJdbcUrl(url);
        config.setUsername(props.getProperty("db.username", DEFAULT_USER));
        config.setPassword(props.getProperty("db.password", ""));
        // App de escritorio con un solo usuario: un pool pequeño es suficiente.
        config.setMaximumPoolSize(5);
        try {
            return new HikariDataSource(config);
        } catch (RuntimeException e) {
            throw new IllegalStateException("No fue posible abrir la base de datos H2: " + url, e);
        }
    }

    private static Properties loadProperties() {
        try (InputStream in = DatabaseConfig.class.getResourceAsStream("/" + PROPERTIES_FILE)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró " + PROPERTIES_FILE);
            }
            Properties props = new Properties();
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Error leyendo " + PROPERTIES_FILE, e);
        }
    }

    /** Ejecuta el script DDL (idempotente) sentencia por sentencia. */
    private static void runScript(DataSource ds, String script) {
        try (InputStream in = DatabaseConfig.class.getResourceAsStream("/" + script)) {
            if (in == null) {
                LOG.warn("No se encontró el script DDL {}", script);
                return;
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.strip().startsWith("--"))
                    .collect(Collectors.joining("\n"));

            try (Connection conn = ds.getConnection(); Statement stmt = conn.createStatement()) {
                for (String statement : sql.split(";")) {
                    if (!statement.isBlank()) {
                        stmt.execute(statement);
                    }
                }
            }
            LOG.info("DDL ejecutado: {}", script);
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Error ejecutando el script " + script, e);
        }
    }
}
