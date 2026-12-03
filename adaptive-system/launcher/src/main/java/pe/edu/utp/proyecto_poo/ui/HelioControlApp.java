package pe.edu.utp.proyecto_poo.ui;

import java.nio.file.Path;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import pe.edu.utp.proyecto_poo.launcher.AppConfig;
import pe.edu.utp.proyecto_poo.launcher.EnergyService;
import pe.edu.utp.proyecto_poo.launcher.Main;
import pe.edu.utp.proyecto_poo.persistence.ConexionSQLite;

/** Inicia la interfaz Swing; con --web o --demo delega en el launcher web o de consola. */
public final class HelioControlApp {
    private HelioControlApp() { }

    public static void main(String[] args) {
        var opciones = List.of(args);
        if (opciones.contains("--web") || opciones.contains("--demo")) {
            Main.main(args);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            try {
                EnergyService servicio = Main.preparar(AppConfig.cargar(System.getenv("HELIO_CONFIG")),
                        new ConexionSQLite(Path.of(System.getenv().getOrDefault("HELIO_DB", "control_energetico.db"))));
                new HelioControlFrame(servicio).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "No se pudo iniciar HelioControl.\n\n" + e.getMessage(),
                        "HelioControl", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
