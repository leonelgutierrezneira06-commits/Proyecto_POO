package pe.edu.utp.proyecto_poo.core;

import java.util.function.Predicate;
import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Result;
import pe.edu.utp.proyecto_poo.api.Strategy;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;

/** Plugin de prueba: el núcleo se verifica sin ninguna estrategia real en el classpath. */
final class EstrategiaFalsa implements Strategy<EnergyInput, EnergyResult> {
    private final String id;
    private final Predicate<Context> admite;
    private final Predicate<EnergyInput> ejecuta;
    int ejecuciones;

    EstrategiaFalsa(String id, Predicate<Context> admite, Predicate<EnergyInput> ejecuta) {
        this.id = id;
        this.admite = admite;
        this.ejecuta = ejecuta;
    }

    @Override public String id() { return id; }

    @Override public boolean supports(Context context) { return admite.test(context); }

    @Override
    public Result<EnergyResult> execute(EnergyInput input) {
        if (!supports(new Context(input.getLoad(), input.getTemperature(), input.getDeviceType()))) {
            throw new AssertionError(id + " se ejecutó fuera de sus condiciones válidas.");
        }
        ejecuciones++;
        if (!ejecuta.test(input)) return Result.failure("rechazo simulado", 0);
        double p = input.getConsumption();
        return Result.success(new EnergyResult(p, p / 2, p == 0 ? 0 : 50, "acción", id), "ok", 0);
    }
}
