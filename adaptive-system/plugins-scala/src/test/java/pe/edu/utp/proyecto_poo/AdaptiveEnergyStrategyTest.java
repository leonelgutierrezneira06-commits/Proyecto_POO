/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package pe.edu.utp.proyecto_poo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Result;
import pe.edu.utp.proyecto_poo.api.Strategy;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;

public class AdaptiveEnergyStrategyTest {

    // Cargar la estrategia desarrollada en Scala
    @SuppressWarnings("unchecked")
    private Strategy<EnergyInput, EnergyResult>
            crearEstrategia() throws Exception {

        Class<?> clase = Class.forName(
            "pe.edu.utp.proyecto_poo.plugins.scala.AdaptiveEnergyStrategy"
        );

        Object objeto =
                clase.getDeclaredConstructor().newInstance();

        assertTrue(objeto instanceof Strategy);

        return (Strategy<EnergyInput, EnergyResult>) objeto;
    }

    // PRUEBA 1: Identificador
    @Test
    public void testIdentificador() throws Exception {

        var estrategia = crearEstrategia();

        assertEquals("adaptive-scala", estrategia.id());
    }

    // PRUEBA 2: Carga dentro del rango
    @Test
    public void testCargaValida() throws Exception {

        var estrategia = crearEstrategia();

        assertTrue(estrategia.supports(
                new Context(60, 60, "PC")));
    }

    // PRUEBA 3: Limites 40% y 75%
    @Test
    public void testLimitesCarga() throws Exception {

        var estrategia = crearEstrategia();

        assertTrue(estrategia.supports(
                new Context(40, 60, "PC")));

        assertTrue(estrategia.supports(
                new Context(75, 60, "PC")));
    }

    // PRUEBA 4: Cargas fuera del rango
    @Test
    public void testCargaInvalida() throws Exception {

        var estrategia = crearEstrategia();

        assertFalse(estrategia.supports(
                new Context(39, 60, "PC")));

        assertFalse(estrategia.supports(
                new Context(76, 60, "PC")));
    }

    // PRUEBA 5: Ahorro del 10%
    @Test
    public void testAhorroDiezPorCiento() throws Exception {

        var estrategia = crearEstrategia();

        EnergyInput entrada =
                new EnergyInput(100, 60, 60, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertTrue(resultado.isSuccess());

        assertEquals(90.0,
                resultado.getData().getFinalConsumption(),
                0.001);

        assertEquals(10.0,
                resultado.getData().getSavingPercentage(),
                0.001);
    }

    // PRUEBA 6: Consumo negativo
    @Test
    public void testConsumoNegativo() throws Exception {

        var estrategia = crearEstrategia();

        EnergyInput entrada =
                new EnergyInput(-100, 60, 60, "PC");

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        assertFalse(resultado.isSuccess());
        assertNull(resultado.getData());
    }

    // PRUEBA 7: Entrada nula
    @Test
    public void testEntradaNula() throws Exception {

        var estrategia = crearEstrategia();

        Result<EnergyResult> resultado =
                estrategia.execute(null);

        assertFalse(resultado.isSuccess());
        assertNull(resultado.getData());
    }
}