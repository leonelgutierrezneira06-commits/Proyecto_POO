package pe.edu.utp.proyecto_poo.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;

class EnergyControllerTest {
    private static final StrategySelector.Rules REGLAS = new StrategySelector.Rules(40, 70, 85,
            new StrategySelector.Roles("a", "r", "d"));

    private final EstrategiaFalsa ahorro = new EstrategiaFalsa("a", c -> true, i -> true);
    private final EstrategiaFalsa rendimiento = new EstrategiaFalsa("r",
            c -> c.getLoad() >= 70 && c.getTemperature() >= 0 && c.getTemperature() < 85, i -> true);
    private final EstrategiaFalsa adaptativa = new EstrategiaFalsa("d",
            c -> c.getLoad() >= 40 && c.getLoad() <= 75, i -> i.getTemperature() >= 0);

    private EnergyController controller(EstrategiaFalsa respaldo) {
        return new EnergyController(new Monitor(), new StrategySelector(REGLAS,
                Map.of("a", respaldo, "r", rendimiento, "d", adaptativa)));
    }

    private String elegida(double carga, double temperatura) {
        return controller(ahorro).evaluar(lectura(carga, temperatura)).resultado().getStrategyId();
    }

    private static EnergyInput lectura(double carga, double temperatura) {
        return new EnergyInput(500, temperatura, carga, "PC");
    }

    @Test
    void respetaPrioridadesYLimites() {
        assertEquals("a", elegida(39.99, 84.99));
        assertEquals("d", elegida(40, 30));
        assertEquals("d", elegida(69.99, 30));
        assertEquals("r", elegida(70, 84.99));
        assertEquals("r", elegida(75, 30));
        assertEquals("d", elegida(60, 85));
        assertEquals("d", elegida(75, 85));
    }

    @Test
    void recurreAlRespaldoSiElPluginNoAdmiteLaLectura() {
        var evaluacion = controller(ahorro).evaluar(lectura(82, 91));
        assertEquals("a", evaluacion.resultado().getStrategyId());
        assertTrue(evaluacion.regla().contains("d no admite la lectura. Respaldo: a."));
        assertEquals(0, adaptativa.ejecuciones);
    }

    @Test
    void recurreAlRespaldoSiElPluginDevuelveUnFallo() {
        var evaluacion = controller(ahorro).evaluar(lectura(50, -5));
        assertEquals("a", evaluacion.resultado().getStrategyId());
        assertTrue(evaluacion.regla().contains("rechazo simulado"));
    }

    @Test
    void fallaSiTampocoElRespaldoAdmiteLaLectura() {
        var limitado = new EstrategiaFalsa("a", c -> c.getLoad() < 40, i -> true);
        assertThrows(IllegalStateException.class, () -> controller(limitado).evaluar(lectura(98, 90)));
        assertEquals(0, limitado.ejecuciones);
    }

    @Test
    void ningunaEstrategiaSeEjecutaFueraDeSusCondiciones() {
        // EstrategiaFalsa lanza AssertionError si se ejecuta con supports() == false.
        for (double carga : new double[]{0, 39.99, 40, 69.99, 70, 75, 75.01, 90, 100}) {
            for (double temperatura : new double[]{-30, -0.01, 0, 74.99, 75, 84.99, 85, 120}) {
                assertNotNull(elegida(carga, temperatura));
            }
        }
    }

    @Test
    void elModoManualNoUsaRespaldo() {
        var c = controller(ahorro);
        assertEquals("d", c.evaluar(lectura(60, 30), "d").resultado().getStrategyId());
        assertEquals("Selección manual del usuario.", c.evaluar(lectura(90, 30), "a").regla());
        assertThrows(IllegalArgumentException.class, () -> c.evaluar(lectura(82, 91), "d"));
        assertThrows(IllegalArgumentException.class, () -> c.evaluar(lectura(50, -5), "d"));
        assertThrows(IllegalArgumentException.class, () -> c.evaluar(lectura(60, 30), "otra"));
    }

    @Test
    void exigeLosPluginsDeTodosLosRoles() {
        assertThrows(IllegalArgumentException.class,
                () -> new StrategySelector(REGLAS, Map.of("a", ahorro, "r", rendimiento)));
    }
}
