CREATE TABLE IF NOT EXISTS dispositivo (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL CHECK (length(trim(nombre)) BETWEEN 1 AND 80),
    tipo TEXT NOT NULL CHECK (length(trim(tipo)) BETWEEN 1 AND 60),
    consumo_vatios REAL NOT NULL CHECK (consumo_vatios BETWEEN 0 AND 1000000)
);

CREATE TABLE IF NOT EXISTS registro (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    dispositivo_id INTEGER REFERENCES dispositivo(id) ON DELETE SET NULL,
    dispositivo_nombre TEXT NOT NULL,
    tipo TEXT NOT NULL,
    fecha_hora TEXT NOT NULL,
    escenario TEXT NOT NULL,
    carga REAL NOT NULL CHECK (carga BETWEEN 0 AND 100),
    temperatura REAL NOT NULL CHECK (temperatura BETWEEN -30 AND 120),
    potencia_original REAL NOT NULL CHECK (potencia_original BETWEEN 0 AND 1000000),
    potencia_final REAL NOT NULL CHECK (potencia_final BETWEEN 0 AND potencia_original),
    ahorro_porcentaje REAL NOT NULL CHECK (ahorro_porcentaje BETWEEN 0 AND 100),
    estrategia TEXT NOT NULL,
    regla TEXT NOT NULL,
    accion TEXT NOT NULL,
    tiempo_ms INTEGER NOT NULL CHECK (tiempo_ms >= 0)
);

CREATE INDEX IF NOT EXISTS idx_registro_dispositivo ON registro(dispositivo_id);
