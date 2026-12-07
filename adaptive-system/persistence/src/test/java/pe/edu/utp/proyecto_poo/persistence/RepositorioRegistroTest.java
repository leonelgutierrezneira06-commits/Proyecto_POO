package pe.edu.utp.proyecto_poo.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;

/** Pruebas unitarias CRUD para RepositorioRegistro en SQLite. */
class RepositorioRegistroTest {
    @TempDir Path directorio;

    @Test
    void guardaYListaRegistrosOrdenadosPorFecha() throws Exception {
        var db = new ConexionSQLite(directorio.resolve("registros.db"));
        db.crearTablasIniciales();
        var repoDisp = new RepositorioDispositivo(db);
        var repoReg = new RepositorioRegistro(db);

        DISPOSITIVO disp = repoDisp.guardar(new DISPOSITIVO(0, "Panel Solar", "Generador", 1200));

        REGISTRO primero = repoReg.guardar(new REGISTRO(0, disp.getId(), disp.getNombre(), disp.getTipo(),
                "2026-05-10T08:00:00Z", "Normal", 45.0, 32.0, 1200.0, 1200.0, 0.0,
                "OperacionNormal", "R03", "Mantener potencia nominal", 12));

        REGISTRO segundo = repoReg.guardar(new REGISTRO(0, disp.getId(), disp.getNombre(), disp.getTipo(),
                "2026-05-10T14:30:00Z", "Carga Alta", 85.0, 58.0, 1200.0, 960.0, 20.0,
                "AhorroModerado", "R01", "Reducir potencia en 20%", 15));

        assertTrue(primero.id() > 0);
        List<REGISTRO> lista = repoReg.obtenerTodos();
        assertEquals(2, lista.size());
        assertEquals(segundo.id(), lista.get(0).id());
    }

    @Test
    void guardaLoteActualizaYEliminaRegistro() throws Exception {
        var db = new ConexionSQLite(directorio.resolve("lote.db"));
        db.crearTablasIniciales();
        var repoReg = new RepositorioRegistro(db);

        var r1 = new REGISTRO(0, null, "Bateria A", "Almacenamiento", "2026-05-11T10:00:00Z",
                "Normal", 50.0, 30.0, 800.0, 800.0, 0.0, "OperacionNormal", "R03", "Sin cambios", 8);
        var r2 = new REGISTRO(0, null, "Inversor B", "Inversor", "2026-05-11T11:00:00Z",
                "Critico", 96.0, 88.0, 1000.0, 500.0, 50.0, "AhorroCritico", "R02", "Reducir 50%", 10);

        List<REGISTRO> guardados = repoReg.guardarLote(List.of(r1, r2));
        assertEquals(2, guardados.size());

        REGISTRO original = guardados.get(0);
        REGISTRO modificado = new REGISTRO(original.id(), null, original.dispositivoNombre(),
                original.tipo(), original.fechaHora(), "Ajustado", 60.0, 35.0,
                800.0, 640.0, 20.0, "AhorroModerado", "R01", "Reducir 20%", 9);

        var actualizado = repoReg.actualizar(modificado);
        assertTrue(actualizado.isPresent());
        assertEquals("Ajustado", actualizado.get().escenario());
        assertEquals(640.0, actualizado.get().potenciaFinal(), 0.001);

        assertTrue(repoReg.eliminar(original.id()));
        assertEquals(1, repoReg.obtenerTodos().size());
    }
}
