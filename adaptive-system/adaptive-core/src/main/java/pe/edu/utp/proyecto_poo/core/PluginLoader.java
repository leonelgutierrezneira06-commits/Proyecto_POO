package pe.edu.utp.proyecto_poo.core;

import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pe.edu.utp.proyecto_poo.api.Strategy;
import pe.edu.utp.proyecto_poo.domain.EnergyInput;
import pe.edu.utp.proyecto_poo.domain.EnergyResult;

/** Carga y valida las clases indicadas en la configuración mediante Reflection. */
public final class PluginLoader {
    public Map<String, Strategy<EnergyInput, EnergyResult>> cargar(List<String> clases) {
        Map<String, Strategy<EnergyInput, EnergyResult>> plugins = new LinkedHashMap<>();
        for (String nombre : clases) {
            var plugin = instanciar(nombre);
            String id = plugin.id();
            if (id == null || id.isBlank() || plugins.putIfAbsent(id, plugin) != null) {
                throw new IllegalArgumentException("ID de plugin vacío o repetido en " + nombre + ".");
            }
        }
        return Map.copyOf(plugins);
    }

    @SuppressWarnings("unchecked")
    private Strategy<EnergyInput, EnergyResult> instanciar(String nombre) {
        try {
            Class<?> tipo = Class.forName(nombre, false, PluginLoader.class.getClassLoader());
            boolean contratoValido = Arrays.stream(tipo.getGenericInterfaces()).anyMatch(
                    interfaz -> interfaz instanceof ParameterizedType firma
                            && firma.getRawType() == Strategy.class
                            && Arrays.equals(firma.getActualTypeArguments(),
                                    new Class<?>[]{EnergyInput.class, EnergyResult.class}));
            if (!Modifier.isPublic(tipo.getModifiers()) || Modifier.isAbstract(tipo.getModifiers())
                    || !contratoValido) {
                throw new IllegalArgumentException("Contrato de plugin inválido: " + nombre);
            }
            return (Strategy<EnergyInput, EnergyResult>) tipo.getConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError error) {
            throw new IllegalArgumentException("No se pudo cargar el plugin " + nombre + ".", error);
        }
    }
}
