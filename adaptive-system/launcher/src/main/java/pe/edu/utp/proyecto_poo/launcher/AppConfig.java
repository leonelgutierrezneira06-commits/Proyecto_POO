package pe.edu.utp.proyecto_poo.launcher;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import pe.edu.utp.proyecto_poo.core.StrategySelector;

/** Configuración editable de los umbrales y de las clases de plugin. */
public record AppConfig(StrategySelector.Rules reglas, List<String> plugins) {
    static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public AppConfig {
        if (reglas == null || plugins == null || plugins.isEmpty()
                || plugins.stream().anyMatch(n -> n == null || n.isBlank())) {
            throw new IllegalArgumentException("config.json requiere reglas y una lista de plugins.");
        }
        plugins = List.copyOf(plugins);
    }

    public static AppConfig cargar(String ruta) throws IOException {
        Path local = Path.of(ruta == null ? "config/config.json" : ruta);
        try (InputStream stream = ruta != null || Files.exists(local)
                ? Files.newInputStream(local) : AppConfig.class.getResourceAsStream("/config/config.json")) {
            if (stream == null) throw new IOException("No se encontró config.json.");
            return JSON.readerFor(AppConfig.class)
                    .with(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES).readValue(stream);
        }
    }
}
