package pe.edu.utp.proyecto_poo.persistence;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;

/** Implementa el CRUD de dispositivos con parámetros preparados. */
public final class RepositorioDispositivo {
    private final ConexionSQLite bd;

    public RepositorioDispositivo(ConexionSQLite bd) {
        this.bd = bd;
    }

    public DISPOSITIVO guardar(DISPOSITIVO dispositivo) throws SQLException {
        String sql = "INSERT INTO dispositivo(nombre, tipo, consumo_vatios) VALUES(?,?,?) RETURNING *";
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql)) {
            bind(ps, dispositivo);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("SQLite no devolvió el dispositivo creado.");
                return leer(rs);
            }
        }
    }

    public List<DISPOSITIVO> obtenerTodos() throws SQLException {
        String sql = "SELECT * FROM dispositivo ORDER BY nombre COLLATE NOCASE, id";
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql); var rs = ps.executeQuery()) {
            List<DISPOSITIVO> lista = new ArrayList<>();
            while (rs.next()) lista.add(leer(rs));
            return lista;
        }
    }

    public Optional<DISPOSITIVO> buscar(int id) throws SQLException {
        try (var con = bd.conectar();
             var ps = con.prepareStatement("SELECT * FROM dispositivo WHERE id = ?")) {
            ps.setInt(1, id);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        }
    }

    public boolean actualizar(DISPOSITIVO dispositivo) throws SQLException {
        String sql = "UPDATE dispositivo SET nombre=?, tipo=?, consumo_vatios=? WHERE id=?";
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql)) {
            bind(ps, dispositivo);
            ps.setInt(4, dispositivo.getId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean eliminar(int id) throws SQLException {
        try (var con = bd.conectar(); var ps = con.prepareStatement("DELETE FROM dispositivo WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private void bind(PreparedStatement ps, DISPOSITIVO d) throws SQLException {
        ps.setString(1, d.getNombre());
        ps.setString(2, d.getTipo());
        ps.setDouble(3, d.getConsumoVatios());
    }

    private DISPOSITIVO leer(ResultSet rs) throws SQLException {
        return new DISPOSITIVO(rs.getInt("id"), rs.getString("nombre"),
                rs.getString("tipo"), rs.getDouble("consumo_vatios"));
    }
}
