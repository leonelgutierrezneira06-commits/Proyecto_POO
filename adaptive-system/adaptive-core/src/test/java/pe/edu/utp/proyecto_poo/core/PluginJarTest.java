package pe.edu.utp.proyecto_poo.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pe.edu.utp.proyecto_poo.api.Context;
import pe.edu.utp.proyecto_poo.api.Strategy;

/** Compila un plugin que no está en el classpath, lo empaqueta y lo carga desde el JAR. */
class PluginJarTest {
    // En target y no en @TempDir: Windows no borra un JAR que el plugin mantiene abierto.
    private static final Path JAR = Path.of("target", "plugin-externo.jar");

    @BeforeAll
    static void crearJar() throws Exception {
        Path dir = Files.createDirectories(Path.of("target", "plugin-externo"));
        Path fuente = Files.writeString(dir.resolve("Externo.java"), """
                import pe.edu.utp.proyecto_poo.api.*;
                import pe.edu.utp.proyecto_poo.domain.*;
                public class Externo implements Strategy<EnergyInput, EnergyResult> {
                    public String id() { return "externo"; }
                    public boolean supports(Context c) { return Auxiliar.SI; }
                    public Result<EnergyResult> execute(EnergyInput i) { return Result.failure("x", 0); }
                }
                class Auxiliar { static final Boolean SI = Boolean.TRUE; }
                """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-proc:none", "-cp", System.getProperty("java.class.path"), "-d", dir.toString(), fuente.toString()));
        try (var jar = new JarOutputStream(Files.newOutputStream(JAR))) {
            for (String clase : new String[]{"Externo.class", "Auxiliar.class"}) {
                jar.putNextEntry(new JarEntry(clase));
                jar.write(Files.readAllBytes(dir.resolve(clase)));
            }
        }
    }

    @Test
    void cargaYUsaUnPluginDeUnJarExterno() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("Externo"));
        var plugin = assertInstanceOf(Strategy.class, PluginLoader.cargarInstanciaPlugin(JAR.toString(), "Externo"));
        assertEquals("externo", plugin.id());
        // Necesita una segunda clase del JAR después de la carga.
        assertTrue(plugin.supports(new Context(50, 30, "PC")));
    }

    @Test
    void rechazaUnaClaseQueNoCumpleElContrato() {
        assertNull(PluginLoader.cargarInstanciaPlugin(JAR.toString(), "java.lang.String"));
        assertNull(PluginLoader.cargarInstanciaPlugin(JAR.toString(), "NoExiste"));
    }
}
