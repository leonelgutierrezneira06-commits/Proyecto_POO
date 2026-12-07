package pe.edu.utp.proyecto_poo.persistence;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;

class RepositorioDispositivoTest {
    @TempDir Path directorio;

    @Test
    void conservaDispositivosDelEsquemaAnterior() throws Exception {
        var db = new ConexionSQLite(directorio.resolve("control.db"));
        try (var con = db.conectar(); var stmt = con.createStatement()) {
            stmt.execute("CREATE TABLE dispositivo(id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT NOT NULL, tipo TEXT, consumo_vatios REAL)");
            stmt.execute("INSERT INTO dispositivo(nombre, tipo, consumo_vatios) VALUES ('PC anterior', 'PC Escritorio', 750)");
        }
        db.crearTablasIniciales();
        var repo = new RepositorioDispositivo(db);
        var recuperado = repo.obtenerTodos().getFirst();
        assertEquals("PC anterior", recuperado.getNombre());
        assertEquals("PC Escritorio", recuperado.getTipo());
        assertEquals(750, recuperado.getConsumoVatios(), 0.001);
        assertTrue(repo.buscar(recuperado.getId()).isPresent());
        var nuevo = repo.guardar(new DISPOSITIVO(0, "Equipo nuevo", "Inversor", 500));
        assertNotEquals(recuperado.getId(), nuevo.getId());
    }

    @Test
    void revierteLoteSiUnaFilaEsInvalida() throws Exception {
        var db = new ConexionSQLite(directorio.resolve("control.db"));
        db.crearTablasIniciales();
        var repo = new RepositorioRegistro(db);
        var correcto = registro(30);
        var incorrecto = registro(130);
        assertThrows(SQLException.class, () -> repo.guardarLote(List.of(correcto, incorrecto)));
        assertTrue(repo.obtenerTodos().isEmpty());
    }

    private static REGISTRO registro(double carga) {
        return new REGISTRO(0, null, "Equipo", "Inversor", "2026-01-01T00:00:00Z", "Prueba",
                carga, 40, 500, 350, 30, "ECO_ENERGIA", "Regla", "Acción", 0);
    }
}
