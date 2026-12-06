package pe.edu.utp.proyecto_poo.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestiona las conexiones independientes a la base de datos SQLite y la inicializacion
 * transaccional del esquema de tablas del sistema HelioControl.
 *
 * @author Camila
 * @version 1.0
 */
public final class ConexionSQLite {
    private final Path archivo;

    /**
     * Construye el gestor de conexion normalizando la ruta del archivo SQLite.
     *
     * @param archivo ruta del archivo de base de datos SQLite.
     */
    public ConexionSQLite(Path archivo) {
        this.archivo = archivo.toAbsolutePath().normalize();
    }

    /**
     * Abre una nueva conexion JDBC hacia SQLite habilitando claves foraneas y tiempo de espera.
     *
     * @return conexion activa lista para ejecutar consultas.
     * @throws SQLException si ocurre un error al abrir o configurar la conexion.
     */
    public Connection conectar() throws SQLException {
        Connection conexion = DriverManager.getConnection("jdbc:sqlite:" + archivo);
        try (var stmt = conexion.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute("PRAGMA busy_timeout = 5000");
            return conexion;
        } catch (SQLException e) {
            try {
                conexion.close();
            } catch (SQLException cierre) {
                e.addSuppressed(cierre);
            }
            throw e;
        }
    }

    /**
     * Crea el directorio destino si no existe y ejecuta el script SQL inicial de forma atomica.
     *
     * @throws IOException si no se encuentra o no se puede leer el recurso {@code /db/schema.sql}.
     * @throws SQLException si falla alguna sentencia DDL durante la creacion de tablas.
     */
    public void crearTablasIniciales() throws IOException, SQLException {
        Files.createDirectories(archivo.getParent());
        try (var recurso = ConexionSQLite.class.getResourceAsStream("/db/schema.sql")) {
            if (recurso == null) throw new IOException("No se encontró db/schema.sql.");
            String sql = new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
            try (var conexion = conectar(); var stmt = conexion.createStatement()) {
                conexion.setAutoCommit(false);
                try {
                    for (String sentencia : sql.split(";")) {
                        if (!sentencia.isBlank()) stmt.execute(sentencia);
                    }
                    conexion.commit();
                } catch (SQLException e) {
                    conexion.rollback();
                    throw e;
                }
            }
        }
    }
}
