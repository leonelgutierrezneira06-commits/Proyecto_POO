package pe.edu.utp.proyecto_poo.launcher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Sirve el panel web y la API en la interfaz local. */
public final class WebServer implements AutoCloseable {
    private static final int MAX_BODY = 16_384;
    private static final Map<String, String> ASSETS = Map.of(
            "/", "text/html; charset=utf-8", "/app.css", "text/css; charset=utf-8",
            "/app.js", "text/javascript; charset=utf-8", "/marca.svg", "image/svg+xml");
    private final HttpServer servidor;
    private final ExecutorService executor = Executors.newFixedThreadPool(6);
    private final EnergyService servicio;
    private final AppConfig config;

    public WebServer(int port, EnergyService servicio, AppConfig config) throws IOException {
        this.servicio = servicio;
        this.config = config;
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        servidor.setExecutor(executor);
        servidor.createContext("/", this::atender);
    }

    public void start() { servidor.start(); }

    public int port() { return servidor.getAddress().getPort(); }

    @Override
    public void close() {
        servidor.stop(0);
        executor.shutdownNow();
    }

    private void atender(HttpExchange request) throws IOException {
        try (request) {
            String host = request.getRequestHeaders().getFirst("Host");
            if (!("127.0.0.1:" + port()).equalsIgnoreCase(host)
                    && !("localhost:" + port()).equalsIgnoreCase(host)) {
                error(request, 403, "Usa la dirección local del panel.");
                return;
            }
            request.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            request.getResponseHeaders().set("Content-Security-Policy",
                    "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'");
            request.getResponseHeaders().set("Cache-Control", "no-store");
            try {
                String path = request.getRequestURI().getPath();
                if (path.startsWith("/api/")) api(request, path);
                else archivo(request, path);
            } catch (NoSuchElementException e) {
                error(request, 404, e.getMessage());
            } catch (JsonProcessingException e) {
                error(request, 400, "Revisa los campos y el formato de los datos.");
            } catch (IllegalArgumentException e) {
                error(request, 400, e.getMessage());
            } catch (SQLException e) {
                System.err.println("SQLite: " + e.getMessage());
                error(request, 503, "SQLite no pudo completar la operación. Reintenta en unos segundos.");
            } catch (IllegalStateException e) {
                System.err.println("Evaluación: " + e.getMessage());
                error(request, 500, "El controlador no pudo completar la evaluación.");
            }
        }
    }

    private void api(HttpExchange request, String path) throws IOException, SQLException {
        String metodo = request.getRequestMethod();
        if ("GET".equals(metodo)) {
            switch (path) {
                case "/api/meta" -> json(request, 200, Map.of("reglas", config.reglas(),
                        "escenarios", ScenarioRunner.ESCENARIOS));
                case "/api/dispositivos" -> json(request, 200, servicio.dispositivos());
                case "/api/registros" -> json(request, 200, servicio.registros());
                default -> error(request, 404, "Ruta desconocida.");
            }
            return;
        }
        if ("POST".equals(metodo)) {
            switch (path) {
                case "/api/dispositivos" -> json(request, 201,
                        servicio.guardarEquipo(null, leer(request, EnergyService.Equipo.class)));
                case "/api/registros" -> json(request, 201,
                        servicio.guardarLectura(null, leer(request, EnergyService.Lectura.class)));
                case "/api/escenarios" -> json(request, 201,
                        servicio.ejecutarEscenarios(leer(request, EscenarioRequest.class).id()));
                default -> error(request, 404, "Ruta desconocida.");
            }
            return;
        }

        String[] partes = path.split("/", -1);
        if (partes.length != 4 || !("dispositivos".equals(partes[2]) || "registros".equals(partes[2]))) {
            error(request, 404, "Ruta desconocida.");
            return;
        }
        boolean equipos = "dispositivos".equals(partes[2]);
        long id = Long.parseLong(partes[3]);
        if (id <= 0 || (equipos && id > Integer.MAX_VALUE)) throw new IllegalArgumentException("ID inválido.");
        switch (metodo) {
            case "PUT" -> {
                if (equipos) json(request, 200, servicio.guardarEquipo((int) id, leer(request, EnergyService.Equipo.class)));
                else json(request, 200, servicio.guardarLectura(id, leer(request, EnergyService.Lectura.class)));
            }
            case "DELETE" -> {
                if (equipos) servicio.eliminarEquipo((int) id);
                else servicio.eliminarLectura(id);
                request.sendResponseHeaders(204, -1);
            }
            default -> error(request, 405, "Método no permitido.");
        }
    }

    private void archivo(HttpExchange request, String path) throws IOException {
        String tipo = ASSETS.get(path);
        if (tipo == null) {
            error(request, 404, "Recurso desconocido.");
            return;
        }
        if (!"GET".equals(request.getRequestMethod())) {
            error(request, 405, "Método no permitido.");
            return;
        }
        try (var archivo = WebServer.class.getResourceAsStream("/web" + ("/".equals(path) ? "/index.html" : path))) {
            if (archivo == null) error(request, 404, "Recurso desconocido.");
            else responder(request, 200, tipo, archivo.readAllBytes());
        }
    }

    private <T> T leer(HttpExchange request, Class<T> tipo) throws IOException {
        String contentType = request.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !"application/json".equals(contentType.split(";", 2)[0].strip().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Envía los datos en formato JSON.");
        }
        byte[] bytes = request.getRequestBody().readNBytes(MAX_BODY + 1);
        if (bytes.length > MAX_BODY) throw new IllegalArgumentException("La solicitud supera el tamaño permitido.");
        T data = AppConfig.JSON.readerFor(tipo)
                .with(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES).readValue(bytes);
        if (data == null) throw new IllegalArgumentException("La solicitud requiere datos.");
        return data;
    }

    private void json(HttpExchange request, int code, Object body) throws IOException {
        responder(request, code, "application/json; charset=utf-8", AppConfig.JSON.writeValueAsBytes(body));
    }

    private void error(HttpExchange request, int code, String mensaje) throws IOException {
        json(request, code, Map.of("mensaje", mensaje));
    }

    private void responder(HttpExchange request, int code, String type, byte[] body) throws IOException {
        request.getResponseHeaders().set("Content-Type", type);
        request.sendResponseHeaders(code, body.length);
        request.getResponseBody().write(body);
    }

    private record EscenarioRequest(String id) {}
}
