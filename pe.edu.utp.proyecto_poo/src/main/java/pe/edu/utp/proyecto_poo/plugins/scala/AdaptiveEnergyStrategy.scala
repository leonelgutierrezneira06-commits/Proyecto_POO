
package pe.edu.utp.proyecto_poo.plugins.scala

import pe.edu.utp.proyecto_poo.api.{Strategy, Context, Result}
import pe.edu.utp.proyecto_poo.domain.{EnergyInput, EnergyResult}

class AdaptiveEnergyStrategy extends Strategy[EnergyInput, EnergyResult] {

  override def id(): String = "adaptive-scala"

  override def supports(context: Context): Boolean = {
    context != null &&
    java.lang.Double.isFinite(context.getLoad()) &&
    context.getLoad() >= 40.0 &&
    context.getLoad() <= 75.0
  }

  override def execute(input: EnergyInput): Result[EnergyResult] = {

    if (input == null) {
      return Result.failure[EnergyResult]("Entrada nula", 0L)
    }

    if (!java.lang.Double.isFinite(input.getConsumption()) ||
        input.getConsumption() < 0.0 ||
        !java.lang.Double.isFinite(input.getTemperature()) ||
        input.getTemperature() < 0.0 ||
        input.getDeviceType() == null ||
        input.getDeviceType().trim().isEmpty() ||
        !supports(new Context(input.getLoad(),
                              input.getTemperature(),
                              input.getDeviceType()))) {
      return Result.failure[EnergyResult]("Datos no validos", 0L)
    }

    val original = input.getConsumption()
    val consumoFinal = original * 0.90
    val ahorro = if (original == 0.0) 0.0 else 10.0

    val resultado = new EnergyResult(
      original,
      consumoFinal,
      ahorro,
      "Simulacion de ajuste adaptativo (10% de ahorro)",
      id()
    )

    Result.success[EnergyResult](
      resultado,
      "Estrategia Adaptive ejecutada",
      0L
    )
  }
}
