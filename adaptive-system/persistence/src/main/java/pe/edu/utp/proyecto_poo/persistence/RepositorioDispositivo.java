package pe.edu.utp.proyecto_poo.persistence;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;

/**
 * Repositorio encargado de las operaciones CRUD de {@link DISPOSITIVO} en SQLite
 * mediante sentencias preparadas.
 *
 * @author Camila
 * @version 1.0
 */
public final class RepositorioDispositivo {
    private final ConexionSQLite bd;

    /**
     * Inicializa el repositorio con la conexion SQLite provista.
     *
     * @param bd gestor de conexion a la base de datos.
     */
    public RepositorioDispositivo(ConexionSQLite bd) {
        this.bd = bd;
    }

    /**
     * Inserta un nuevo dispositivo en la base de datos y retorna la entidad con su ID generado.
     *
     * @param dispositivo datos del dispositivo a registrar.
     * @return dispositivo persistido con su identificador asignado.
     * @throws SQLException si falla la insercion o no se devuelve el registro creado.
     */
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

    /**
     * Recupera todos los dispositivos ordenados alfabeticamente por nombre sin distinguir mayusculas.
     *
     * @return lista de dispositivos registrados.
     * @throws SQLException si ocurre un error al consultar la tabla {@code dispositivo}.
     */
    public List<DISPOSITIVO> obtenerTodos() throws SQLException {
        String sql = "SELECT * FROM dispositivo ORDER BY nombre COLLATE NOCASE, id";
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql); var rs = ps.executeQuery()) {
            List<DISPOSITIVO> lista = new ArrayList<>();
            while (rs.next()) lista.add(leer(rs));
            return lista;
        }
    }

    /**
     * Busca un dispositivo especifico por su identificador unico.
     *
     * @param id identificador del dispositivo.
     * @return {@link Optional} con el dispositivo encontrado, o vacio si no existe.
     * @throws SQLException si ocurre un error durante la consulta.
     */
    public Optional<DISPOSITIVO> buscar(int id) throws SQLException {
        try (var con = bd.conectar();
             var ps = con.prepareStatement("SELECT * FROM dispositivo WHERE id = ?")) {
            ps.setInt(1, id);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Actualiza los datos de un dispositivo existente identificado por su ID.
     *
     * @param dispositivo entidad con el ID existente y los nuevos valores.
     * @return {@code true} si se actualizo exactamente un registro; {@code false} en caso contrario.
     * @throws SQLException si ocurre un error al ejecutar la actualizacion.
     */
    public boolean actualizar(DISPOSITIVO dispositivo) throws SQLException {
        String sql = "UPDATE dispositivo SET nombre=?, tipo=?, consumo_vatios=? WHERE id=?";
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql)) {
            bind(ps, dispositivo);
            ps.setInt(4, dispositivo.getId());
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Elimina un dispositivo de la base de datos por su identificador.
     *
     * @param id identificador del dispositivo a eliminar.
     * @return {@code true} si el registro fue eliminado; {@code false} si no existia.
     * @throws SQLException si ocurre un error al ejecutar el borrado.
     */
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
