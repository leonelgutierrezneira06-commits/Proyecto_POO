/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pe.edu.utp.proyecto_poo;

import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Result;
import pe.edu.utp.proyecto_poo.api.Strategy;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;
import pe.edu.utp.proyecto_poo.plugins.java.PerformanceEnergyStrategy;

public class MainGuillermo {

    public static void main(String[] args) {

        System.out.println("=================================");
        System.out.println("   PROYECTO POO - GUILLERMO");
        System.out.println("   SIMULADOR DE ENERGIA");
        System.out.println("=================================");

        // Estrategia Performance - Java
        Strategy<EnergyInput, EnergyResult> performance =
                new PerformanceEnergyStrategy();

        EnergyInput entradaPerformance =
                new EnergyInput(100, 60, 80, "PC");

        System.out.println("\n--- PERFORMANCE (JAVA) ---");

        ejecutarEstrategia(performance, entradaPerformance);

        // Estrategia Adaptive - Scala
        System.out.println("\n--- ADAPTIVE (SCALA) ---");

        try {
            Class<?> clase = Class.forName(
                "pe.edu.utp.proyecto_poo.plugins.scala.AdaptiveEnergyStrategy"
            );

            Object objeto = clase.getDeclaredConstructor().newInstance();

            if (!(objeto instanceof Strategy<?, ?>)) {
                System.out.println("La clase no implementa Strategy.");
                return;
            }

            @SuppressWarnings("unchecked")
            Strategy<EnergyInput, EnergyResult> adaptive =
                    (Strategy<EnergyInput, EnergyResult>) objeto;

            EnergyInput entradaAdaptive =
                    new EnergyInput(100, 60, 60, "PC");

            ejecutarEstrategia(adaptive, entradaAdaptive);

        } catch (ReflectiveOperationException e) {
            System.out.println(
                "No se pudo cargar la estrategia Scala: "
                + e.getMessage()
            );
        }

        System.out.println("\nSimulaciones finalizadas.");
    }

    private static void ejecutarEstrategia(
            Strategy<EnergyInput, EnergyResult> estrategia,
            EnergyInput entrada) {

        Context contexto = new Context(
                entrada.getLoad(),
                entrada.getTemperature(),
                entrada.getDeviceType()
        );

        System.out.println("Estrategia: " + estrategia.id());

        if (!estrategia.supports(contexto)) {
            System.out.println("Contexto no compatible.");
            return;
        }

        Result<EnergyResult> resultado =
                estrategia.execute(entrada);

        if (resultado.isSuccess()) {

            EnergyResult datos = resultado.getData();

            System.out.println("Consumo original: "
                    + entrada.getConsumption() + " W");

            System.out.println("Consumo final: "
                    + datos.getFinalConsumption() + " W");

            System.out.println("Ahorro: "
                    + datos.getSavingPercentage() + " %");

        } else {
            System.out.println("La simulacion fue rechazada.");
        }
    }
}