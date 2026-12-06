package pe.edu.utp.proyecto_poo.launcher;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import pe.edu.utp.proyecto_poo.core.EnergyController;
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;
import pe.edu.utp.proyecto_poo.persistence.RepositorioDispositivo;
import pe.edu.utp.proyecto_poo.persistence.RepositorioRegistro;

/** Operaciones que comparten la interfaz web y la demostración de consola. */
public final class EnergyService {
    public record Lectura(Integer dispositivoId, String dispositivoNombre, String tipo,
            double potencia, double carga, double temperatura) {}
    public record Equipo(String nombre, String tipo, double consumoVatios) {}

    private final EnergyController controller;
    private final RepositorioDispositivo dispositivos;
    private final RepositorioRegistro registros;

    public EnergyService(EnergyController controller, RepositorioDispositivo dispositivos,
            RepositorioRegistro registros) {
        this.controller = controller;
        this.dispositivos = dispositivos;
        this.registros = registros;
    }

    public List<DISPOSITIVO> dispositivos() throws SQLException {
        return dispositivos.obtenerTodos();
    }

    public List<REGISTRO> registros() throws SQLException {
        return registros.obtenerTodos();
    }

    public DISPOSITIVO guardarEquipo(Integer id, Equipo equipo) throws SQLException {
        String nombre = texto(equipo.nombre(), 80, "nombre");
        String tipo = texto(equipo.tipo(), 60, "tipo");
        double potencia = equipo.consumoVatios();
        if (!Double.isFinite(potencia) || potencia < 0 || potencia > 1_000_000) {
            throw new IllegalArgumentException("La potencia nominal debe estar entre 0 y 1 000 000 W.");
        }
        var dispositivo = new DISPOSITIVO(id == null ? 0 : id, nombre, tipo, potencia);
        if (id == null) return dispositivos.guardar(dispositivo);
        if (!dispositivos.actualizar(dispositivo)) throw new NoSuchElementException("Dispositivo inexistente.");
        return dispositivo;
    }

    public void eliminarEquipo(int id) throws SQLException {
        if (!dispositivos.eliminar(id)) throw new NoSuchElementException("Dispositivo inexistente.");
    }

    public REGISTRO guardarLectura(Long id, Lectura lectura) throws SQLException {
        REGISTRO registro = evaluar(id == null ? 0 : id, lectura, "Simulación manual");
        if (id == null) return registros.guardar(registro);
        return registros.actualizar(registro)
                .orElseThrow(() -> new NoSuchElementException("Registro inexistente."));
    }

    /** Guarda una lectura nueva; con estrategiaId nulo la selección es automática. */
    public REGISTRO simular(Lectura lectura, String estrategiaId) throws SQLException {
        return registros.guardar(evaluar(0, lectura, "Simulación manual", estrategiaId));
    }

    public void eliminarLectura(long id) throws SQLException {
        if (!registros.eliminar(id)) throw new NoSuchElementException("Registro inexistente.");
    }

    public List<REGISTRO> ejecutarEscenarios(String id) throws SQLException {
        List<ScenarioRunner.Scenario> escenarios = "todos".equals(id)
                ? ScenarioRunner.ESCENARIOS : List.of(ScenarioRunner.obtener(id));
        var resultados = new java.util.ArrayList<REGISTRO>();
        for (var escenario : escenarios) {
            var lectura = new Lectura(null, escenario.tipo(), escenario.tipo(),
                    escenario.potencia(), escenario.carga(), escenario.temperatura());
            resultados.add(evaluar(0, lectura, escenario.nombre()));
        }
        return registros.guardarLote(resultados);
    }

    private REGISTRO evaluar(long id, Lectura lectura, String escenario) throws SQLException {
        return evaluar(id, lectura, escenario, null);
    }

    private REGISTRO evaluar(long id, Lectura lectura, String escenario, String estrategiaId)
            throws SQLException {
        String nombre = lectura.dispositivoNombre();
        String tipo = lectura.tipo();
        if (lectura.dispositivoId() != null) {
            var dispositivo = dispositivos.buscar(lectura.dispositivoId())
                    .orElseThrow(() -> new NoSuchElementException("Dispositivo inexistente."));
            nombre = dispositivo.getNombre();
            tipo = dispositivo.getTipo();
        }
        nombre = texto(nombre, 80, "nombre");
        tipo = texto(tipo, 60, "tipo");
        var entrada = new EnergyInput(lectura.potencia(), lectura.temperatura(), lectura.carga(), tipo);
        var evaluacion = estrategiaId == null ? controller.evaluar(entrada)
                : controller.evaluar(entrada, estrategiaId);
        var r = evaluacion.resultado();
        return new REGISTRO(id, lectura.dispositivoId(), nombre, tipo, Instant.now().toString(),
                escenario, lectura.carga(), lectura.temperatura(), r.getOriginalConsumption(),
                r.getFinalConsumption(), r.getSavingPercentage(), r.getStrategyId(),
                evaluacion.regla(), r.getAction(), evaluacion.tiempoMs());
    }

    private static String texto(String valor, int limite, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > limite) {
            throw new IllegalArgumentException("Ingresa " + campo + " de hasta " + limite + " caracteres.");
        }
        return valor.strip();
    }
}
