package pe.edu.utp.proyecto_poo.launcher;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import pe.edu.utp.proyecto_poo.core.EnergyController;
import pe.edu.utp.proyecto_poo.core.Monitor;
import pe.edu.utp.proyecto_poo.core.PluginLoader;
import pe.edu.utp.proyecto_poo.core.StrategySelector;
import pe.edu.utp.proyecto_poo.persistence.ConexionSQLite;
import pe.edu.utp.proyecto_poo.persistence.RepositorioDispositivo;
import pe.edu.utp.proyecto_poo.persistence.RepositorioRegistro;

/** Arranca el panel local o ejecuta los tres escenarios en consola. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        try {
            var opciones = List.of(args);
            var config = AppConfig.cargar(System.getenv("HELIO_CONFIG"));
            var db = new ConexionSQLite(Path.of(System.getenv().getOrDefault("HELIO_DB", "control_energetico.db")));
            EnergyService servicio = preparar(config, db);
            if (opciones.contains("--demo")) {
                for (var r : servicio.ejecutarEscenarios("todos")) {
                    System.out.printf(Locale.ROOT, "%s | %s | %.2f W → %.2f W | %.2f %% de ahorro%n",
                            r.escenario(), r.estrategia(), r.potenciaOriginal(), r.potenciaFinal(), r.ahorroPorcentaje());
                }
                return;
            }

            int puerto = Integer.parseInt(System.getenv().getOrDefault("HELIO_PORT", "8080"));
            var web = new WebServer(puerto, servicio, config);
            web.start();
            Runtime.getRuntime().addShutdownHook(new Thread(web::close, "helio-shutdown"));
            String url = "http://127.0.0.1:" + web.port();
            System.out.println("HelioControl disponible en " + url);
            if (opciones.contains("--abrir") && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                try {
                    Desktop.getDesktop().browse(URI.create(url));
                } catch (IOException e) {
                    System.out.println("Abre el enlace en tu navegador.");
                }
            }
        } catch (Exception e) {
            System.err.println("No se pudo iniciar HelioControl. " + e.getMessage());
            System.exit(1);
        }
    }

    public static EnergyService preparar(AppConfig config, ConexionSQLite db) throws Exception {
        var plugins = new PluginLoader().cargar(config.plugins());
        var controller = new EnergyController(new Monitor(), new StrategySelector(config.reglas(), plugins));
        db.crearTablasIniciales();
        return new EnergyService(controller, new RepositorioDispositivo(db), new RepositorioRegistro(db));
    }
}
