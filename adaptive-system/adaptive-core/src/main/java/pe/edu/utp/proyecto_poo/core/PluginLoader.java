package pe.edu.utp.proyecto_poo.core;

import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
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
        return cargar(clases, PluginLoader.class.getClassLoader());
    }

    /** Carga las clases con el cargador indicado, que debe seguir abierto mientras se usen los plugins. */
    public Map<String, Strategy<EnergyInput, EnergyResult>> cargar(List<String> clases, ClassLoader cargador) {
        Map<String, Strategy<EnergyInput, EnergyResult>> plugins = new LinkedHashMap<>();
        for (String nombre : clases) {
            var plugin = instanciar(nombre, cargador);
            String id = plugin.id();
            if (id == null || id.isBlank() || plugins.putIfAbsent(id, plugin) != null) {
                throw new IllegalArgumentException("ID de plugin vacío o repetido en " + nombre + ".");
            }
        }
        return Map.copyOf(plugins);
    }

    /**
     * Carga un plugin desde un JAR externo y valida su contrato. Devuelve null si no es posible.
     * Procede del PluginLoader de la rama main. El cargador queda abierto mientras el plugin
     * siga en uso, porque puede necesitar más clases del JAR.
     */
    public static Object cargarInstanciaPlugin(String rutaJar, String nombreClaseCompleto) {
        Path jar = Path.of(rutaJar);
        if (!Files.isRegularFile(jar)) {
            System.err.println("[PluginLoader] No se encontró el JAR: " + rutaJar);
            return null;
        }
        try {
            var cargador = new URLClassLoader(new URL[]{jar.toUri().toURL()}, PluginLoader.class.getClassLoader());
            return new PluginLoader().instanciar(nombreClaseCompleto, cargador);
        } catch (MalformedURLException | IllegalArgumentException e) {
            System.err.println("[PluginLoader] No se pudo cargar el plugin: " + e.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Strategy<EnergyInput, EnergyResult> instanciar(String nombre, ClassLoader cargador) {
        try {
            Class<?> tipo = Class.forName(nombre, false, cargador);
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
