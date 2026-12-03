/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package pe.edu.utp.proyecto_poo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Result;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;
import pe.edu.utp.proyecto_poo.plugins.java.PerformanceEnergyStrategy;

public class PerformanceEnergyStrategyTest {

    private final PerformanceEnergyStrategy estrategia =
            new PerformanceEnergyStrategy();

    // PRUEBA 1: Identificador de estrategia
    @Test
    public void testIdentificador() {
        assertEquals("performance", estrategia.id());
    }

    // PRUEBA 2: Validar carga permitida
    @Test
    public void testCargaValida() {
        Context contexto = new Context(80, 60, "PC");

        assertTrue(estrategia.supports(contexto));
    }

    // PRUEBA 3: Verificar ahorro del 5 %
    @Test
    public void testAhorroDelCincoPorCiento() {
        EnergyInput entrada =
                new EnergyInput(100, 60, 80, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertTrue(resultado.isSuccess());

        assertEquals(95.0,
                resultado.getData().getFinalConsumption(),
                0.001);

        assertEquals(5.0,
                resultado.getData().getSavingPercentage(),
                0.001);
    }

    // PRUEBA 4: Carga alta sin ahorro
    @Test
    public void testCargaAltaSinAhorro() {
        EnergyInput entrada =
                new EnergyInput(100, 60, 95, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertTrue(resultado.isSuccess());

        assertEquals(100.0,
                resultado.getData().getFinalConsumption(),
                0.001);

        assertEquals(0.0,
                resultado.getData().getSavingPercentage(),
                0.001);
    }

    // PRUEBA 5: Rechazar consumo negativo
    @Test
    public void testConsumoNegativo() {
        EnergyInput entrada =
                new EnergyInput(-100, 60, 80, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertFalse(resultado.isSuccess());
        assertNull(resultado.getData());
    }

    // PRUEBA 6: Rechazar temperatura invalida
    @Test
    public void testTemperaturaInvalida() {
        EnergyInput entrada =
                new EnergyInput(100, 85, 80, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertFalse(resultado.isSuccess());
        assertNull(resultado.getData());
    }
}