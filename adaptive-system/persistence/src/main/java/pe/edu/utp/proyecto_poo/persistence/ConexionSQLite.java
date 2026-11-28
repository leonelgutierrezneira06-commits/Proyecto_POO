package pe.edu.utp.proyecto_poo.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Abre conexiones SQLite independientes y aplica el esquema de forma transaccional. */
public final class ConexionSQLite {
    private final Path archivo;

    public ConexionSQLite(Path archivo) {
        this.archivo = archivo.toAbsolutePath().normalize();
    }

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
