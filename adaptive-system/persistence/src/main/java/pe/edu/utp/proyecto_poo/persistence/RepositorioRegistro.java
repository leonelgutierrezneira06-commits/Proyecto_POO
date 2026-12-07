package pe.edu.utp.proyecto_poo.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;

/**
 * Persiste el historial de metricas energeticas, la regla evaluada y la accion ejecutada
 * en cada ciclo adaptativo.
 *
 * @author Camila
 * @version 1.0
 */
public final class RepositorioRegistro {
    private static final String INSERT = """
        INSERT INTO registro(dispositivo_id, dispositivo_nombre, tipo, fecha_hora,
            escenario, carga, temperatura, potencia_original, potencia_final,
            ahorro_porcentaje, estrategia, regla, accion, tiempo_ms)
        VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING *
        """;
    private final ConexionSQLite bd;

    /**
     * Inicializa el repositorio de registros con la conexion SQLite indicada.
     *
     * @param bd gestor de conexion a la base de datos.
     */
    public RepositorioRegistro(ConexionSQLite bd) {
        this.bd = bd;
    }

    /**
     * Guarda un registro individual de ejecucion y devuelve la entidad con su ID asignado.
     *
     * @param registro datos de la ejecucion a persistir.
     * @return registro almacenado con su identificador generado.
     * @throws SQLException si ocurre un error al insertar el registro.
     */
    public REGISTRO guardar(REGISTRO registro) throws SQLException {
        try (var conexion = bd.conectar()) {
            return insertar(conexion, registro);
        }
    }

    /**
     * Inserta una lista de registros dentro de una unica transaccion atomica.
     * Si alguna fila falla las restricciones, revierte toda la operacion.
     *
     * @param registros coleccion de registros a guardar en lote.
     * @return lista de registros persistidos con sus respectivos IDs.
     * @throws SQLException si alguna insercion falla y se ejecuta rollback.
     */
    public List<REGISTRO> guardarLote(List<REGISTRO> registros) throws SQLException {
        try (var conexion = bd.conectar()) {
            conexion.setAutoCommit(false);
            try {
                List<REGISTRO> guardados = new ArrayList<>();
                for (REGISTRO r : registros) guardados.add(insertar(conexion, r));
                conexion.commit();
                return guardados;
            } catch (SQLException e) {
                conexion.rollback();
                throw e;
            }
        }
    }

    private REGISTRO insertar(Connection conexion, REGISTRO registro) throws SQLException {
        try (var ps = conexion.prepareStatement(INSERT)) {
            bind(ps, registro);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("SQLite no devolvió el registro creado.");
                return leer(rs);
            }
        }
    }

    /**
     * Obtiene todo el historial de ejecuciones ordenado cronologicamente de mas reciente a mas antiguo.
     *
     * @return lista completa de registros historicos.
     * @throws SQLException si ocurre un error al consultar la tabla {@code registro}.
     */
    public List<REGISTRO> obtenerTodos() throws SQLException {
        try (var con = bd.conectar(); var ps = con.prepareStatement("SELECT * FROM registro ORDER BY julianday(fecha_hora) DESC, id DESC");
             var rs = ps.executeQuery()) {
            List<REGISTRO> lista = new ArrayList<>();
            while (rs.next()) lista.add(leer(rs));
            return lista;
        }
    }

    /**
     * Actualiza un registro historico existente y devuelve su version actualizada.
     *
     * @param registro registro con el ID existente y los campos modificados.
     * @return {@link Optional} con el registro actualizado, o vacio si el ID no existe.
     * @throws SQLException si ocurre un error durante la actualizacion.
     */
    public Optional<REGISTRO> actualizar(REGISTRO registro) throws SQLException {
        String sql = """
            UPDATE registro SET dispositivo_id=?, dispositivo_nombre=?, tipo=?, fecha_hora=?,
                escenario=?, carga=?, temperatura=?, potencia_original=?, potencia_final=?,
                ahorro_porcentaje=?, estrategia=?, regla=?, accion=?, tiempo_ms=?
            WHERE id=? RETURNING *
            """;
        try (var con = bd.conectar(); var ps = con.prepareStatement(sql)) {
            bind(ps, registro);
            ps.setLong(15, registro.id());
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Elimina un registro historico segun su identificador.
     *
     * @param id identificador del registro a borrar.
     * @return {@code true} si el registro existia y fue eliminado; {@code false} en caso contrario.
     * @throws SQLException si ocurre un error al ejecutar la eliminacion.
     */
    public boolean eliminar(long id) throws SQLException {
        try (var con = bd.conectar(); var ps = con.prepareStatement("DELETE FROM registro WHERE id=?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private static void bind(PreparedStatement ps, REGISTRO r) throws SQLException {
        if (r.dispositivoId() == null) ps.setNull(1, Types.INTEGER);
        else ps.setInt(1, r.dispositivoId());
        ps.setString(2, r.dispositivoNombre());
        ps.setString(3, r.tipo());
        ps.setString(4, r.fechaHora());
        ps.setString(5, r.escenario());
        ps.setDouble(6, r.carga());
        ps.setDouble(7, r.temperatura());
        ps.setDouble(8, r.potenciaOriginal());
        ps.setDouble(9, r.potenciaFinal());
        ps.setDouble(10, r.ahorroPorcentaje());
        ps.setString(11, r.estrategia());
        ps.setString(12, r.regla());
        ps.setString(13, r.accion());
        ps.setLong(14, r.tiempoMs());
    }

    private static REGISTRO leer(ResultSet rs) throws SQLException {
        int dispositivo = rs.getInt("dispositivo_id");
        Integer dispositivoId = rs.wasNull() ? null : dispositivo;
        return new REGISTRO(rs.getLong("id"), dispositivoId,
                rs.getString("dispositivo_nombre"), rs.getString("tipo"), rs.getString("fecha_hora"),
                rs.getString("escenario"), rs.getDouble("carga"), rs.getDouble("temperatura"),
                rs.getDouble("potencia_original"), rs.getDouble("potencia_final"),
                rs.getDouble("ahorro_porcentaje"), rs.getString("estrategia"),
                rs.getString("regla"), rs.getString("accion"), rs.getLong("tiempo_ms"));
    }
}
