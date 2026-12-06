package pe.edu.utp.proyecto_poo.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;

class CrudPersistenciaTest {
    @TempDir Path directorio;
    private ConexionSQLite db;

    @BeforeEach
    void crearBase() throws Exception {
        db = new ConexionSQLite(directorio.resolve("control.db"));
        db.crearTablasIniciales();
    }

    /** Adaptada de RepositorioDispositivoTest de integracion-estrategias: ahora usa una base temporal. */
    @Test
    void guardaYRecuperaUnDispositivo() throws Exception {
        var repo = new RepositorioDispositivo(db);
        repo.guardar(new DISPOSITIVO(0, "PC_PRUEBA", "PC Escritorio", 750));
        var recuperado = repo.obtenerTodos().stream()
                .filter(d -> "PC_PRUEBA".equals(d.getNombre())).findFirst().orElse(null);
        assertNotNull(recuperado, "No se encontro el dispositivo en SQLite");
        assertEquals("PC Escritorio", recuperado.getTipo());
        assertEquals(750.0, recuperado.getConsumoVatios(), 0.001);

        recuperado.setNombre("PC_EDITADA");
        assertTrue(repo.actualizar(recuperado));
        assertEquals("PC_EDITADA", repo.buscar(recuperado.getId()).orElseThrow().getNombre());
        assertTrue(repo.eliminar(recuperado.getId()));
        assertTrue(repo.buscar(recuperado.getId()).isEmpty());
    }

    @Test
    void creaLeeActualizaYEliminaRegistros() throws Exception {
        var repo = new RepositorioRegistro(db);
        var creado = repo.guardar(registro(0, 350));
        assertTrue(creado.id() > 0);
        assertEquals(creado, repo.obtenerTodos().getFirst());
        assertEquals(400, repo.actualizar(registro(creado.id(), 400)).orElseThrow().potenciaFinal());
        assertTrue(repo.actualizar(registro(9999, 400)).isEmpty());
        assertTrue(repo.eliminar(creado.id()));
        assertFalse(repo.eliminar(creado.id()));
    }

    private static REGISTRO registro(long id, double potenciaFinal) {
        return new REGISTRO(id, null, "Equipo", "Inversor", "2026-01-01T00:00:00Z", "Prueba",
                30, 40, 500, potenciaFinal, (500 - potenciaFinal) / 5, "ECO_ENERGIA", "Regla", "Acción", 0);
    }
}
