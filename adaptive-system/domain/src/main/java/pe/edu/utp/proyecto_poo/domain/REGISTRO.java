package pe.edu.utp.proyecto_poo.domain;

/** Ejecución histórica. El nombre y el tipo conservan los datos del momento de la evaluación. */
public record REGISTRO(long id, Integer dispositivoId, String dispositivoNombre, String tipo,
        String fechaHora, String escenario, double carga, double temperatura, double potenciaOriginal,
        double potenciaFinal, double ahorroPorcentaje, String estrategia, String regla,
        String accion, long tiempoMs) {}
