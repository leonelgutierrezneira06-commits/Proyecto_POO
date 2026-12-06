package pe.edu.utp.proyecto_poo.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;

class ExportacionCsvTest {
    @Test
    void escapaComillasYNeutralizaFormulas() {
        String csv = HelioControlFrame.csv(List.of(new REGISTRO(1, null, "=SUMA(A1)", "PC \"A\"",
                "2026-01-01T00:00:00Z", "Prueba", 30, -5, 500, 350, 30, "ECO_ENERGIA", "Regla", "Acción", 0)));
        String[] lineas = csv.split("\r\n");
        assertEquals(2, lineas.length);
        assertEquals("\"1\",\"2026-01-01T00:00:00Z\",\"'=SUMA(A1)\",\"PC \"\"A\"\"\",\"500.0\",\"350.0\","
                + "\"30.0\",\"30.0\",\"-5.0\",\"ECO_ENERGIA\",\"Regla\",\"Acción\"", lineas[1]);
    }
}
