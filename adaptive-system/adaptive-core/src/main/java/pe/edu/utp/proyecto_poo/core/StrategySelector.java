package pe.edu.utp.proyecto_poo.core;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Strategy;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;

/** Aplica las reglas en orden de prioridad y nunca entrega un plugin que rechace la lectura. */
public final class StrategySelector {
    /** Identificador del plugin que cumple cada función; se define en config.json. */
    public record Roles(String ahorro, String rendimiento, String adaptativa) {
        public Roles {
            if (Stream.of(ahorro, rendimiento, adaptativa).anyMatch(id -> id == null || id.isBlank())) {
                throw new IllegalArgumentException("config.json requiere los tres roles de plugin.");
            }
        }
    }

    public record Rules(double cargaEco, double cargaPerformance, double temperaturaAlta, Roles roles) {
        public Rules {
            if (!Double.isFinite(cargaEco) || !Double.isFinite(cargaPerformance)
                    || !Double.isFinite(temperaturaAlta) || cargaEco <= 0
                    || cargaEco > cargaPerformance || cargaPerformance < 70
                    || cargaPerformance > 100 || temperaturaAlta <= 0 || temperaturaAlta > 85) {
                throw new IllegalArgumentException("Umbrales inválidos en config.json.");
            }
            if (roles == null) throw new IllegalArgumentException("config.json requiere los roles de plugin.");
        }
    }

    public record Decision(Strategy<EnergyInput, EnergyResult> plugin, String regla) {}

    private final Map<String, Strategy<EnergyInput, EnergyResult>> plugins;
    private final List<ReglaSeleccion> reglas;
    private final String respaldoId;

    public StrategySelector(Rules rules, Map<String, Strategy<EnergyInput, EnergyResult>> plugins) {
        this.plugins = Map.copyOf(plugins);
        Roles roles = rules.roles();
        Stream.of(roles.ahorro(), roles.rendimiento(), roles.adaptativa())
                .filter(id -> !this.plugins.containsKey(id)).findFirst()
                .ifPresent(id -> { throw new IllegalArgumentException("Falta el plugin " + id + "."); });
        respaldoId = roles.ahorro();
        reglas = List.of(
                new ReglaTermica(roles.adaptativa(), rules.temperaturaAlta()),
                new ReglaRendimiento(roles.rendimiento(), rules.cargaPerformance()),
                new ReglaAhorro(roles.ahorro(), rules.cargaEco()),
                new ReglaIntermedia(roles.adaptativa()));
    }

    /** Selección automática. Si el plugin de la regla no admite la lectura, recurre al respaldo. */
    public Decision seleccionar(Context contexto) {
        ReglaSeleccion regla = reglas.stream()
                .filter(r -> r.aplica(contexto, plugins.get(r.pluginId())))
                .findFirst().orElseThrow();
        var plugin = plugins.get(regla.pluginId());
        return plugin.supports(contexto) ? new Decision(plugin, regla.motivo())
                : respaldo(contexto, regla.motivo() + " " + regla.pluginId() + " no admite la lectura.");
    }

    /** Selección manual: no hay respaldo, la estrategia pedida debe admitir la lectura. */
    public Decision elegir(String pluginId, Context contexto) {
        var plugin = plugins.get(pluginId);
        if (plugin == null) throw new IllegalArgumentException("Estrategia desconocida: " + pluginId + ".");
        if (!plugin.supports(contexto)) {
            throw new IllegalArgumentException("La estrategia " + pluginId + " no admite esta lectura.");
        }
        return new Decision(plugin, "Selección manual del usuario.");
    }

    /** Devuelve el plugin de ahorro, siempre que admita la lectura. */
    Decision respaldo(Context contexto, String motivo) {
        var plugin = plugins.get(respaldoId);
        if (!plugin.supports(contexto)) {
            throw new IllegalStateException("Ninguna estrategia admite la lectura.");
        }
        return new Decision(plugin, motivo + " Respaldo: " + respaldoId + ".");
    }

    boolean esRespaldo(Strategy<?, ?> plugin) {
        return plugin == plugins.get(respaldoId);
    }
}
