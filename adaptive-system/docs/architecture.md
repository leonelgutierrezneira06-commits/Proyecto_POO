# Arquitectura de HelioControl

## Módulos Maven

| Módulo | Responsabilidad |
|---|---|
| `plugin-api` | Contrato `Strategy<I,O>`, `Context` y `Result<T>` |
| `domain` | `EnergyInput`, `EnergyResult`, `DISPOSITIVO` y `REGISTRO` |
| `adaptive-core` | `Monitor`, reglas, `StrategySelector`, `EnergyController` y `PluginLoader` |
| `plugins-java` | ECO, Performance y el adaptador del contrato original |
| `plugins-scala` | Adaptive en Scala 3.3 |
| `persistence` | SQLite mediante JDBC: CRUD de dispositivos y registros |
| `launcher` | Configuración JSON, servicio, interfaz Swing, panel web y consola |

```mermaid
flowchart LR
  launcher --> core[adaptive-core]
  launcher --> persistence
  launcher --> pj[plugins-java]
  launcher --> ps[plugins-scala]
  core --> api[plugin-api]
  core --> domain
  pj --> api
  pj --> domain
  ps --> api
  ps --> domain
  persistence --> domain
  core -. Reflection .-> pj
  core -. Reflection .-> ps
  persistence --> db[(SQLite)]
```

`adaptive-core` no depende de ningún módulo de plugins: solo conoce `Strategy`.

## Clases principales

```mermaid
classDiagram
  class Strategy~I,O~ {
    <<interface>>
    +id() String
    +supports(Context) boolean
    +execute(I) Result~O~
  }
  Strategy <|.. EstrategiaEcoEnergia
  Strategy <|.. PerformanceEnergyStrategy
  Strategy <|.. AdaptiveEnergyStrategy
  class ReglaSeleccion {
    <<abstract>>
    -String pluginId
    -String motivo
    +aplica(Context, Strategy) boolean*
  }
  ReglaSeleccion <|-- ReglaTermica
  ReglaSeleccion <|-- ReglaRendimiento
  ReglaSeleccion <|-- ReglaAhorro
  ReglaSeleccion <|-- ReglaIntermedia
  StrategySelector *-- ReglaSeleccion
  StrategySelector o-- Strategy
  EnergyController o-- Monitor
  EnergyController o-- StrategySelector
  PluginLoader ..> Strategy : crea y valida
  EnergyService o-- EnergyController
  EnergyService o-- RepositorioDispositivo
  EnergyService o-- RepositorioRegistro
  HelioControlFrame o-- EnergyService
```

## Selección y ejecución

```mermaid
flowchart TD
  A[Monitor valida la lectura] --> B{Temperatura ≥ 85 °C}
  B -- Sí --> AD{Adaptive la admite}
  B -- No --> C{Carga ≥ 70 % y Performance la admite}
  C -- Sí --> P[Performance]
  C -- No --> D{Carga < 40 %}
  D -- Sí --> E[ECO]
  D -- No --> AD
  AD -- Sí --> S[Adaptive]
  AD -- No --> E
  S -- rechaza la lectura --> E
  P -- rechaza la lectura --> E
  S --> R[Validar y guardar en SQLite]
  P --> R
  E --> R
```

- `PluginLoader` lee las clases de `config.json`, comprueba por Reflection que sean públicas, concretas y que implementen `Strategy<EnergyInput, EnergyResult>`, y las construye. También puede cargar un plugin desde un JAR externo.
- `EnergyController` comprueba `supports()` antes de cada `execute()`, también en modo manual y de respaldo, y valida que el resultado sea coherente con la entrada.
- Si Adaptive rechaza una lectura que `supports()` había aceptado (ocurre con temperaturas negativas), se usa ECO y la regla guardada lo explica.

## Conceptos de POO

| Concepto | Dónde |
|---|---|
| Encapsulamiento | Campos privados e inmutables en `Context`, `Result`, `EnergyInput`, `EnergyResult` |
| Abstracción | `Strategy`, `ReglaSeleccion` |
| Herencia | Cuatro reglas que extienden `ReglaSeleccion` |
| Polimorfismo | El selector y el controlador usan `Strategy` y `ReglaSeleccion` |
| Composición | `EnergyController`, `EnergyService` |
| Genéricos, colecciones, streams y lambdas | `Strategy<I,O>`, `Result<T>`, `StrategySelector`, `HelioControlFrame` |

## Persistencia

```mermaid
erDiagram
  dispositivo |o--o{ registro : "0..1 a 0..*"
  dispositivo {
    INTEGER id PK
    TEXT nombre
    TEXT tipo
    REAL consumo_vatios
  }
  registro {
    INTEGER id PK
    INTEGER dispositivo_id FK
    TEXT dispositivo_nombre
    TEXT tipo
    TEXT fecha_hora
    TEXT escenario
    REAL carga
    REAL temperatura
    REAL potencia_original
    REAL potencia_final
    REAL ahorro_porcentaje
    TEXT estrategia
    TEXT regla
    TEXT accion
    INTEGER tiempo_ms
  }
```

Cada registro copia el nombre y el tipo del equipo. Al eliminar un equipo se anula la relación y se conserva su historial.

## API del panel web

| Método | Ruta | Operación |
|---|---|---|
| GET | `/api/meta` | Umbrales y escenarios |
| GET, POST | `/api/dispositivos` | Lista o crea equipos |
| PUT, DELETE | `/api/dispositivos/{id}` | Actualiza o elimina un equipo |
| GET, POST | `/api/registros` | Lista o evalúa lecturas |
| PUT, DELETE | `/api/registros/{id}` | Reevalúa o elimina una lectura |
| POST | `/api/escenarios` | Ejecuta el escenario `id` o `todos` |

## Diagramas Graphviz

Versiones generadas con `dot -Tsvg` a partir de los fuentes `.dot` de `docs/diagrams`.

![Componentes](diagrams/componentes.svg)

![Clases](diagrams/clases.svg)

![Selección de estrategia](diagrams/seleccion.svg)

![Modelo de datos](diagrams/datos.svg)
