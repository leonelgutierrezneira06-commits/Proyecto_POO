package pe.edu.utp.proyecto_poo.ui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Inicio exclusivo de la interfaz: no carga base de datos ni estrategias. */
public final class HelioControlApp {
    private HelioControlApp() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            new HelioControlFrame().setVisible(true);
        });
    }
}
