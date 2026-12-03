package pe.edu.utp.proyecto_poo.core;

import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Result;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;

/** Coordina medición, selección, ejecución y validación de resultados. */
public final class EnergyController {
    public record Evaluation(EnergyResult resultado, String regla, long tiempoMs) {}

    private final Monitor monitor;
    private final StrategySelector selector;

    public EnergyController(Monitor monitor, StrategySelector selector) {
        this.monitor = monitor;
        this.selector = selector;
    }

    /** Selección automática, con respaldo si el plugin elegido rechaza la lectura. */
    public Evaluation evaluar(EnergyInput input) {
        Context contexto = monitor.medir(input);
        var decision = selector.seleccionar(contexto);
        Result<EnergyResult> respuesta = ejecutar(decision, contexto, input);
        if (!respuesta.isSuccess() && !selector.esRespaldo(decision.plugin())) {
            decision = selector.respaldo(contexto, decision.regla() + " " + decision.plugin().id()
                    + " rechazó la lectura (" + respuesta.getMessage() + ").");
            respuesta = ejecutar(decision, contexto, input);
        }
        if (!respuesta.isSuccess()) throw new IllegalStateException(respuesta.getMessage());
        return validar(decision, respuesta, input);
    }

    /** Ejecuta la estrategia elegida por el usuario, sin respaldo. */
    public Evaluation evaluar(EnergyInput input, String pluginId) {
        Context contexto = monitor.medir(input);
        var decision = selector.elegir(pluginId, contexto);
        Result<EnergyResult> respuesta = ejecutar(decision, contexto, input);
        if (!respuesta.isSuccess()) {
            throw new IllegalArgumentException(pluginId + " rechazó la lectura: " + respuesta.getMessage());
        }
        return validar(decision, respuesta, input);
    }

    /** Única vía de ejecución: exige que el plugin admita el contexto. */
    private static Result<EnergyResult> ejecutar(StrategySelector.Decision decision, Context contexto,
            EnergyInput input) {
        if (!decision.plugin().supports(contexto)) {
            throw new IllegalStateException("El plugin " + decision.plugin().id() + " no admite la lectura.");
        }
        Result<EnergyResult> respuesta = decision.plugin().execute(input);
        if (respuesta == null) throw new IllegalStateException("El plugin no devolvió una respuesta.");
        return respuesta;
    }

    private static Evaluation validar(StrategySelector.Decision decision, Result<EnergyResult> respuesta,
            EnergyInput input) {
        EnergyResult resultado = respuesta.getData();
        double original = input.getConsumption();
        double potenciaFinal = resultado.getFinalConsumption();
        double ahorro = original == 0 ? 0 : (original - potenciaFinal) / original * 100;
        if (!decision.plugin().id().equals(resultado.getStrategyId())
                || original != resultado.getOriginalConsumption()
                || !Double.isFinite(potenciaFinal) || potenciaFinal < 0 || potenciaFinal > original
                || !Double.isFinite(resultado.getSavingPercentage())
                || Math.abs(ahorro - resultado.getSavingPercentage()) > 0.001
                || resultado.getAction() == null || resultado.getAction().isBlank()) {
            throw new IllegalStateException("El plugin devolvió un resultado inconsistente.");
        }
        return new Evaluation(resultado, decision.regla(), respuesta.getExecutionTimeMs());
    }
}
