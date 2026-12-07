package pe.edu.utp.proyecto_poo.launcher;

import static org.junit.jupiter.api.Assertions.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.edu.utp.proyecto_poo.core.PluginLoader;
import pe.edu.utp.proyecto_poo.persistence.ConexionSQLite;

class HelioControlTest {
    @TempDir Path directorio;
    private AppConfig config;
    private ConexionSQLite db;
    private EnergyService servicio;

    @BeforeEach
    void preparar() throws Exception {
        config = AppConfig.cargar(null);
        db = new ConexionSQLite(directorio.resolve("control.db"));
        servicio = Main.preparar(config, db);
    }

    @Test
    void ejecutaLosTresPluginsYConservaElHistorial() throws Exception {
        var r = servicio.ejecutarEscenarios("todos");
        assertEquals(List.of("ECO_ENERGIA", "performance", "adaptive-scala"),
                r.stream().map(entrada -> entrada.estrategia()).toList());
        assertEquals(350, r.get(0).potenciaFinal(), 0.001);
        assertEquals(712.5, r.get(1).potenciaFinal(), 0.001);
        assertEquals(810, r.get(2).potenciaFinal(), 0.001);
        assertEquals(10, r.get(2).ahorroPorcentaje(), 0.001);
        var reabierto = Main.preparar(config, db);
        assertEquals(List.of(r.get(2), r.get(1), r.get(0)), reabierto.registros());
    }

    @Test
    void seleccionaEnLosLimitesYRespetaLaPrioridadTermica() throws Exception {
        assertEquals("ECO_ENERGIA", lectura(39.99, 84.99).estrategia());
        assertEquals("adaptive-scala", lectura(40, 30).estrategia());
        assertEquals("adaptive-scala", lectura(69.99, 30).estrategia());
        assertEquals("performance", lectura(70, 84.99).estrategia());
        assertEquals("adaptive-scala", lectura(60, 85).estrategia());
        // Adaptive admite 40-75 % y Performance exige 0 a menos de 85 °C: responde el respaldo.
        assertEquals("ECO_ENERGIA", lectura(98, 85).estrategia());
        assertEquals("ECO_ENERGIA", lectura(25, 85).estrategia());
        assertEquals("ECO_ENERGIA", lectura(90, -1).estrategia());
    }

    @Test
    void validaValoresAntesDePersistir() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> lectura(100.01, 30));
        assertThrows(IllegalArgumentException.class, () -> lectura(30, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> servicio.guardarLectura(null,
                new EnergyService.Lectura(null, "Equipo", "Inversor", -1, 25, 30)));
        assertTrue(servicio.registros().isEmpty());
        var cero = servicio.guardarLectura(null, new EnergyService.Lectura(null, "Equipo", "Inversor", 0, 25, 30));
        assertEquals(0, cero.ahorroPorcentaje());
    }

    @Test
    void respaldaLosRechazosDeAdaptiveYNoEnModoManual() throws Exception {
        assertEquals("ECO_ENERGIA", lectura(50, -5).estrategia());
        var l = new EnergyService.Lectura(null, "Equipo", "Inversor", 900, 82, 91);
        assertThrows(IllegalArgumentException.class, () -> servicio.simular(l, "adaptive-scala"));
        assertEquals(1, servicio.registros().size());
        assertEquals("ECO_ENERGIA", servicio.simular(l, null).estrategia());
        assertEquals("ECO_ENERGIA", servicio.simular(l, "ECO_ENERGIA").estrategia());
        assertEquals("adaptive-scala", servicio.simular(new EnergyService.Lectura(null, "Equipo", "Inversor",
                100, 60, 60), "adaptive-scala").estrategia());
    }

    @Test
    void conservaElEquipoHistoricoYRecalculaCuandoSeEditaUnaLectura() throws Exception {
        var d = servicio.guardarEquipo(null, new EnergyService.Equipo("Inversor A", "Inversor", 750));
        var r = servicio.guardarLectura(null, new EnergyService.Lectura(d.getId(), null, null, 750, 80, 68));
        assertEquals(d.getId(), r.dispositivoId());
        servicio.guardarEquipo(d.getId(), new EnergyService.Equipo("Inversor B", "Inversor", 850));
        assertEquals("Inversor A", servicio.registros().getFirst().dispositivoNombre());
        servicio.eliminarEquipo(d.getId());
        assertNull(servicio.registros().getFirst().dispositivoId());
        var editado = servicio.guardarLectura(r.id(), new EnergyService.Lectura(null, "Inversor A", "Inversor", 500, 30, 40));
        assertEquals(r.id(), editado.id());
        assertEquals("ECO_ENERGIA", editado.estrategia());
        servicio.eliminarLectura(r.id());
        assertTrue(servicio.registros().isEmpty());
    }

    @Test
    void rechazaPluginInexistenteTipoIncorrectoYDuplicado() {
        var loader = new PluginLoader();
        assertThrows(IllegalArgumentException.class, () -> loader.cargar(List.of("plugin.NoExiste")));
        assertThrows(IllegalArgumentException.class, () -> loader.cargar(List.of("java.lang.String")));
        assertThrows(IllegalArgumentException.class,
                () -> loader.cargar(List.of(config.plugins().getFirst(), config.plugins().getFirst())));
    }

    @Test
    void sirveElPanelYLaApiHttp() throws Exception {
        try (var web = new WebServer(0, servicio, config); var cliente = HttpClient.newHttpClient()) {
            web.start();
            String base = "http://127.0.0.1:" + web.port();
            assertTrue(get(cliente, base + "/").body().contains("HelioControl"));
            assertEquals(200, get(cliente, base + "/app.js").statusCode());
            assertTrue(get(cliente, base + "/api/meta").body().contains("adapt"));
            assertEquals(400, post(cliente, base + "/api/escenarios", "{}").statusCode());
            var response = post(cliente, base + "/api/escenarios", "{\"id\":\"todos\"}");
            assertEquals(201, response.statusCode());
            assertTrue(response.body().contains("adaptive-scala"));
            assertEquals(3, AppConfig.JSON.readTree(get(cliente, base + "/api/registros").body()).size());
            assertEquals(404, get(cliente, base + "/no-existe").statusCode());
        }
    }

    private pe.edu.utp.proyecto_poo.domain.REGISTRO lectura(double carga, double temperatura) throws Exception {
        return servicio.guardarLectura(null, new EnergyService.Lectura(null, "Equipo", "Inversor", 500, carga, temperatura));
    }

    private static HttpResponse<String> get(HttpClient c, String url) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(HttpClient c, String url, String body) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
