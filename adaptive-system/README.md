# HelioControl

Sistema autoadaptativo de control energético. Mide carga y temperatura, elige una estrategia Java o Scala mediante reglas y Reflection, y guarda cada decisión en SQLite. Los ahorros son estimaciones de una simulación académica.

## Requisitos

- **JDK 21** en `JAVA_HOME`. Maven rechaza cualquier otra versión.
- Conexión a Internet en la primera compilación. Maven 3.9.11 se obtiene con el Wrapper.

## Compilar y ejecutar

Desde `adaptive-system`, en PowerShell (en Linux o macOS, `./mvnw`):

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk-21"
.\mvnw.cmd -version
.\mvnw.cmd clean verify
.\mvnw.cmd clean install
.\mvnw.cmd -pl launcher exec:java
```

`-pl launcher exec:java` necesita que los demás módulos estén instalados, por eso va después de `clean install`.

También se puede usar el JAR que genera `clean verify`:

```powershell
java -jar launcher/target/launcher-1.0.0-app.jar                # interfaz Swing
java -jar launcher/target/launcher-1.0.0-app.jar --web --abrir  # panel web en http://127.0.0.1:8080
java -jar launcher/target/launcher-1.0.0-app.jar --demo         # tres escenarios en consola
```

`Iniciar_HelioControl.cmd` abre la interfaz y compila antes si falta el JAR. En NetBeans, abre la carpeta `adaptive-system`, selecciona JDK 21 para el proyecto y pulsa F6.

## Motor adaptativo

| Prioridad | Condición | Estrategia |
|---|---|---|
| 1 | Temperatura ≥ 85 °C | Adaptive si admite la lectura; si no, ECO |
| 2 | Carga ≥ 70 % y Performance la admite | Performance |
| 3 | Carga < 40 % | ECO |
| 4 | Resto | Adaptive si la admite; si no, ECO |

| Estrategia | Lenguaje | Condiciones | Ahorro |
|---|---|---|---|
| ECO | Java | Carga 0–100 %, −30 a 120 °C | 30 %, 20 % o 10 % según la carga |
| Performance | Java | Carga 70–100 %, 0 a menos de 85 °C | 5 %, o 0 % con carga ≥ 90 % o ≥ 75 °C |
| Adaptive | Scala | Carga 40–75 %, temperatura no negativa | 10 % |

| Escenario (`--demo`) | Entrada | Estrategia | Potencia final |
|---|---|---|---:|
| Operación ligera | 500 W, 30 %, 40 °C | ECO | 350 W |
| Demanda elevada | 750 W, 80 %, 68 °C | Performance | 712,5 W |
| Presión térmica | 900 W, 60 %, 91 °C | Adaptive | 810 W |

En modo manual no hay respaldo: si la estrategia no admite la lectura, se muestra un error y no se guarda nada.

## Configuración

Los umbrales, los roles y las clases de plugin están en `config/config.json`. Variables de entorno opcionales (ver `.env.example`):

| Variable | Valor predeterminado |
|---|---|
| `HELIO_DB` | `control_energetico.db` |
| `HELIO_CONFIG` | `config/config.json` |
| `HELIO_PORT` | `8080` |

SQLite no usa credenciales. El esquema está en `db/schema.sql` y se aplica al arrancar.

## Documentación

- [Arquitectura y diagramas UML](docs/architecture.md)
- [Reporte de pruebas y cobertura](docs/reporte-pruebas.md)
- `doxygen Doxyfile` genera la referencia en `docs/referencia/html` (requiere Doxygen).

## Créditos y procedencia

El historial de Git conserva los commits de todas las ramas del equipo. **Los créditos individuales están pendientes de confirmación por el equipo.** Lo comprobado hasta ahora:

- La interfaz Swing procede de `HelioControl_Solo_Interfaz_NetBeans (2).zip`. El formulario de equipos y la exportación CSV se adaptaron de `HelioControl_POO_Profesional_NetBeans (4).zip`.
- El panel web procede de `HelioControl.zip`. Los archivos de `adaptive-system` aportados por las ramas `Camila`, `Jose-Laquise` y `Gutierrez_Ronald` coinciden casi en su totalidad con ese ZIP.
- Las estrategias Performance y Adaptive y sus pruebas proceden de la rama `Guillermo`.
- La integración final se hizo con asistencia de Claude, indicada en los commits con `Co-Authored-By`.
