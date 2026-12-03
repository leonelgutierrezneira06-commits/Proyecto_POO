# Reporte de pruebas y cobertura

- **Fecha:** 2 de diciembre de 2026
- **Commit probado:** `522157e` (rama local `interfaz-grafica`). Las secciones «Acción F6 de NetBeans» y «Documentación generada» son posteriores.
- **Entorno:** Windows 11, Temurin JDK 21.0.13.1, Maven 3.9.11 (Wrapper), Scala 3.3.6

## Pruebas automáticas

`mvnw.cmd clean verify`: **BUILD SUCCESS, 40 pruebas, 0 fallos, 0 errores, 0 omitidas.**

| Módulo | Pruebas |
|---|---:|
| adaptive-core | 10 |
| plugins-java | 11 |
| plugins-scala | 7 |
| persistence | 4 |
| launcher | 8 |

Durante las pruebas aparecen tres mensajes `[PluginLoader] No se pudo cargar…` o `No se encontró…`. Son esperados: comprueban que se rechazan plugins inválidos.

## Copia limpia

Se exportó el commit con `git archive` a una carpeta con espacios en la ruta. Es equivalente al ZIP de GitHub, pero no es el ZIP descargado de `main`, que aún no contiene este trabajo.

| Comprobación | Resultado |
|---|---|
| `clean verify`, archivos con LF y repositorio Maven vacío | Correcto, 40 pruebas |
| `clean verify`, archivos con CRLF | Correcto, 40 pruebas |
| `clean install` | Correcto |
| Compilar con JDK 25 y con JDK 26 | Rechazado por Enforcer, como se esperaba |
| JAR con `--demo` | 350 W, 712,5 W y 810 W |
| `-pl launcher exec:java` con `--demo` | Mismos valores |
| `-pl launcher exec:java` sin argumentos | Se abre la ventana Swing |
| JAR con `--web` | Página 200 y los tres escenarios en `/api/escenarios` |
| `Iniciar_HelioControl.cmd --demo` con el JAR ya compilado | Correcto |
| `Iniciar_HelioControl.cmd --demo` sin compilar | Compila y ejecuta |

El primer intento con CRLF **falló**: el POM padre empezaba con una línea vacía y Maven no podía leerlo. Se corrigió en `32e7b67` y se repitieron todas las comprobaciones de la tabla.

## Acción F6 de NetBeans

Se probó `package -Dhelio.run=true -DskipTests=true` en copias sin compilar, con JDK 21. Esta comprobación es posterior a `522157e`.

- El primer intento **falló**: `exec` se ejecutaba antes que `shade` y no encontraba el JAR. Se corrigió en `f48d48f`.
- Después, la ventana se abre con el Maven de NetBeans 31, el de NetBeans 29 y el Wrapper. Al cerrarla, termina con BUILD SUCCESS.
- Tras el cambio, `clean install` volvió a pasar las 40 pruebas.

## Documentación generada

- Doxygen 1.18.0 generó la referencia en `docs/referencia/html`, carpeta que Git ignora. Se usó con Graphviz activado (`HAVE_DOT=YES`) y solo dio un aviso: el gráfico de inclusiones de `HelioControlFrame.java` es demasiado grande. Doxygen no procesa los archivos Scala.
- Graphviz 16.1.2 generó los cuatro SVG de `docs/diagrams`.

## Cobertura de líneas (JaCoCo)

Informe agregado: `launcher/target/site/jacoco-aggregate/index.html`, generado por `clean verify`.

| Módulo | Líneas cubiertas | % |
|---|---:|---:|
| plugin-api | 25/26 | 96,2 |
| domain | 34/38 | 89,5 |
| adaptive-core | 134/139 | 96,4 |
| plugins-java | 115/125 | 92,0 |
| plugins-scala | 30/30 | 100 |
| persistence | 109/118 | 92,4 |
| launcher | 154/883 | 17,4 |
| **Total** | **601/1359** | **44,2** |

El total es bajo porque la interfaz Swing apenas tiene pruebas automáticas (16 de 626 líneas).

## Interfaz Swing

Se manejó la ventana real con un programa auxiliar que no forma parte del repositorio:

- Alta, edición y borrado de equipos, y rechazo de una potencia inválida.
- Modo automático: ECO 350 W, Performance 712,5 W y Adaptive 810 W.
- Respaldo ECO con 82 % y 91 °C, y con 50 % y −5 °C.
- Los tres modos manuales y el rechazo de lecturas no admitidas.
- Al volver a abrir la base seguían los 3 equipos y los 8 registros.

## Cambios en pruebas originales

Solo cambiaron cinco aserciones de `HelioControlTest`, escritas para otra versión de Adaptive. La versión integrada admite carga de 40 a 75 % y ahorra un 10 % fijo.

| Caso | Antes | Ahora | Motivo |
|---|---|---|---|
| Potencia del escenario 3 | 662,76 W | 810 W | 900 W con 10 % de ahorro |
| Ahorro del escenario 3 | 26,36 % | 10 % | Ahorro fijo |
| Carga 98 %, 85 °C | Adaptive | ECO | Carga fuera de 40–75 % |
| Carga 25 %, 85 °C | Adaptive | ECO | Carga fuera de 40–75 % |
| Carga 90 %, −1 °C | Adaptive | ECO | Carga fuera de 40–75 % |

Además, la entrada del escenario 3 pasó a 60 % de carga, con 900 W y 91 °C, para que Adaptive sea válida.

## No comprobado

- El diálogo de guardado del CSV. Su contenido sí tiene una prueba unitaria.
- Linux y macOS.
- Los pasos dentro de la ventana de NetBeans. Sí se ejecutó la misma acción de F6 desde la línea de comandos.

## Limitación conocida

`supports()` de Adaptive no mira la temperatura, pero `execute()` rechaza valores negativos. El motor lo resuelve usando ECO como respaldo. La corrección de fondo corresponde a esa clase.
