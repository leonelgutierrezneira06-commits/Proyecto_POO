package pe.edu.utp.proyecto_poo.launcher;

import java.util.List;

/** Tres lecturas reproducibles para demostrar el cambio automático de estrategia. */
public final class ScenarioRunner {
    public record Scenario(String id, String nombre, String descripcion, String tipo,
            double potencia, double carga, double temperatura, String esperado) {}

    public static final List<Scenario> ESCENARIOS = List.of(
            new Scenario("eco", "Operación ligera", "Demanda baja con temperatura estable.",
                    "Controlador auxiliar", 500, 30, 40, "ECO_ENERGIA"),
            new Scenario("performance", "Demanda elevada", "Carga alta dentro del rango térmico.",
                    "Inversor solar", 750, 80, 68, "performance"),
            new Scenario("adaptive", "Presión térmica", "La temperatura tiene prioridad sobre la demanda.",
                    "Inversor solar", 900, 60, 91, "adaptive-scala"));

    private ScenarioRunner() {}

    public static Scenario obtener(String id) {
        return ESCENARIOS.stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Escenario desconocido."));
    }
}
