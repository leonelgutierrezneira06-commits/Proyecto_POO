package pe.edu.utp.proyecto_poo.core;

import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Strategy;

/**
 * Regla de selección: decide si una lectura corresponde a un plugin.
 * Solo conoce el contrato {@link Strategy} y el identificador configurado, nunca una clase concreta.
 */
public abstract class ReglaSeleccion {
    private final String pluginId;
    private final String motivo;

    protected ReglaSeleccion(String pluginId, String motivo) {
        this.pluginId = pluginId;
        this.motivo = motivo;
    }

    public final String pluginId() { return pluginId; }

    public final String motivo() { return motivo; }

    /** Indica si la regla decide esta lectura. */
    public abstract boolean aplica(Context contexto, Strategy<?, ?> plugin);
}

/** Prioridad térmica: decide siempre que se alcanza el umbral de temperatura. */
final class ReglaTermica extends ReglaSeleccion {
    private final double temperaturaAlta;

    ReglaTermica(String pluginId, double temperaturaAlta) {
        super(pluginId, "Prioridad térmica: se alcanzó el umbral de temperatura.");
        this.temperaturaAlta = temperaturaAlta;
    }

    @Override
    public boolean aplica(Context contexto, Strategy<?, ?> plugin) {
        return contexto.getTemperature() >= temperaturaAlta;
    }
}

/** Carga alta: solo decide si el plugin de rendimiento admite la lectura. */
final class ReglaRendimiento extends ReglaSeleccion {
    private final double cargaMinima;

    ReglaRendimiento(String pluginId, double cargaMinima) {
        super(pluginId, "Carga alta con temperatura apta para rendimiento.");
        this.cargaMinima = cargaMinima;
    }

    @Override
    public boolean aplica(Context contexto, Strategy<?, ?> plugin) {
        return contexto.getLoad() >= cargaMinima && plugin.supports(contexto);
    }
}

/** Carga baja: se prioriza el ahorro. */
final class ReglaAhorro extends ReglaSeleccion {
    private final double cargaMaxima;

    ReglaAhorro(String pluginId, double cargaMaxima) {
        super(pluginId, "Carga baja: se prioriza el ahorro de potencia.");
        this.cargaMaxima = cargaMaxima;
    }

    @Override
    public boolean aplica(Context contexto, Strategy<?, ?> plugin) {
        return contexto.getLoad() < cargaMaxima;
    }
}

/** Resto de lecturas: ajuste intermedio. */
final class ReglaIntermedia extends ReglaSeleccion {
    ReglaIntermedia(String pluginId) {
        super(pluginId, "Ajuste intermedio según la carga.");
    }

    @Override
    public boolean aplica(Context contexto, Strategy<?, ?> plugin) {
        return true;
    }
}
